$ErrorActionPreference = 'Stop'

Set-Location $PSScriptRoot

$script:ProjectRoot = $PSScriptRoot
$script:ToolsRoot = Join-Path $ProjectRoot '.tools'
$script:GradleVersion = '9.4.0'
$script:GradleMinVersion = [version]'9.4.0'
$script:GradleDownloadUrl = "https://services.gradle.org/distributions/gradle-$GradleVersion-bin.zip"

function Get-JavaHome {
    if ($env:JAVA_HOME) {
        $javaExe = Join-Path $env:JAVA_HOME 'bin\java.exe'
        if (Test-Path $javaExe) {
            return $env:JAVA_HOME
        }
    }

    $dCandidates = Get-ChildItem -LiteralPath 'D:\' -Directory -ErrorAction SilentlyContinue | ForEach-Object {
        $javaExe = Join-Path $_.FullName 'bin\java.exe'
        if (Test-Path $javaExe) {
            $releaseFile = Join-Path $_.FullName 'release'
            $score = 0

            if (Test-Path $releaseFile) {
                $releaseText = Get-Content $releaseFile -ErrorAction SilentlyContinue
                if ($releaseText -match 'JAVA_VERSION="?21') {
                    $score = 100
                }
            }

            [pscustomobject]@{
                Path  = $_.FullName
                Score = $score
            }
        }
    } | Sort-Object Score -Descending

    if ($dCandidates) {
        return $dCandidates[0].Path
    }

    throw 'Java 21 was not found on D: and JAVA_HOME is not set to a valid JDK.'
}

function Get-GradleCandidate {
    param(
        [Parameter(Mandatory = $true)]
        [string[]]$Roots
    )

    $candidates = @()

    foreach ($root in $Roots) {
        if (-not $root -or -not (Test-Path $root)) {
            continue
        }

        Get-ChildItem -Path $root -Recurse -File -Filter 'gradle.bat' -ErrorAction SilentlyContinue | ForEach-Object {
            if ($_.FullName -match 'gradle-(\d+(?:\.\d+)+)') {
                $version = [version]$Matches[1]
                if ($version -ge $script:GradleMinVersion) {
                    $candidates += [pscustomobject]@{
                        Path    = $_.FullName
                        Version = $version
                    }
                }
            }
        }
    }

    $candidates |
        Sort-Object Version -Descending |
        Select-Object -First 1
}

function Get-GradleBat {
    $localGradleHome = Join-Path $script:ToolsRoot "gradle-$script:GradleVersion"
    $localGradleBat = Join-Path $localGradleHome 'bin\gradle.bat'
    if (Test-Path $localGradleBat) {
        return $localGradleBat
    }

    $cachedCandidate = Get-GradleCandidate -Roots @(
        (Join-Path $env:USERPROFILE '.gradle\wrapper\dists'),
        $script:ToolsRoot
    )

    if ($cachedCandidate) {
        return $cachedCandidate.Path
    }

    New-Item -ItemType Directory -Force -Path $script:ToolsRoot | Out-Null

    $zipPath = Join-Path $script:ToolsRoot "gradle-$script:GradleVersion-bin.zip"
    $extractRoot = Join-Path $script:ToolsRoot "gradle-$script:GradleVersion"

    if (Test-Path $extractRoot) {
        Remove-Item -LiteralPath $extractRoot -Recurse -Force
    }

    [Net.ServicePointManager]::SecurityProtocol = [Net.SecurityProtocolType]::Tls12

    Write-Host "Downloading Gradle $script:GradleVersion..."
    Write-Host $script:GradleDownloadUrl
    Invoke-WebRequest -Uri $script:GradleDownloadUrl -OutFile $zipPath -UseBasicParsing

    Expand-Archive -LiteralPath $zipPath -DestinationPath $script:ToolsRoot -Force
    Remove-Item -LiteralPath $zipPath -Force

    if (-not (Test-Path $localGradleBat)) {
        throw "Gradle $script:GradleVersion downloaded, but $localGradleBat was not found."
    }

    return $localGradleBat
}

$javaHome = Get-JavaHome
$gradleBat = Get-GradleBat

$env:JAVA_HOME = $javaHome
$env:Path = (Join-Path $javaHome 'bin') + ';' + $env:Path
$env:GRADLE_USER_HOME = Join-Path $ProjectRoot '.gradle-home'
$env:GRADLE_OPTS = '-Dorg.gradle.native=false'

New-Item -ItemType Directory -Force -Path $env:GRADLE_USER_HOME | Out-Null

Write-Host "Using JAVA_HOME: $javaHome"
Write-Host "Using Gradle:    $gradleBat"
Write-Host ''

& $gradleBat --no-daemon --console=plain clean build

if ($LASTEXITCODE -ne 0) {
    exit $LASTEXITCODE
}

$jar = Get-ChildItem -Path (Join-Path $ProjectRoot 'build\libs') -File -Filter '*.jar' -ErrorAction SilentlyContinue |
    Where-Object { $_.Name -notmatch '(-dev|-sources)\.jar$' } |
    Sort-Object LastWriteTime -Descending |
    Select-Object -First 1

if ($jar) {
    Write-Host ''
    Write-Host "Final jar: $($jar.FullName)"
} else {
    Write-Host ''
    Write-Host 'Build finished, but no final jar was found in build\libs.'
}
