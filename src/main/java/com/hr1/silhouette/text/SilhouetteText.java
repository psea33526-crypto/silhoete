package com.hr1.silhouette.text;

import com.hr1.silhouette.config.SilhouetteConfig;
import com.hr1.silhouette.config.SilhouetteLanguage;

import java.util.Locale;

public final class SilhouetteText {
    private SilhouetteText() {
    }

    public static String introWarningTitle() {
        return language() == SilhouetteLanguage.RU ? "ПРЕДУПРЕЖДЕНИЕ" : "WARNING";
    }

    public static String introWarningLine1() {
        return language() == SilhouetteLanguage.RU
            ? "Этот мод - психологический хоррор. Он меняет мир, звук, камеру и поведение сущности."
            : "This mod is a psychological horror experience. It changes the world, audio, camera, and entity behavior.";
    }

    public static String introWarningLine2() {
        return language() == SilhouetteLanguage.RU
            ? "Выберите язык, чтобы сообщения мода были на русском или английском."
            : "Choose a language so the mod's messages appear in Russian or English.";
    }

    public static String introWarningLine3() {
        return language() == SilhouetteLanguage.RU
            ? "Если вы не готовы к ложным звукам, глитчам и вмешательству в мир, лучше не продолжайте."
            : "If you are not ready for false sounds, visual distortion, and world manipulation, do not continue.";
    }

    public static String introButtonRussian() {
        return "Русский";
    }

    public static String introButtonEnglish() {
        return "English";
    }

    public static String commandInvited() {
        return language() == SilhouetteLanguage.RU ? "Приглашение принято." : "The invitation has been accepted.";
    }

    public static String commandSpawned() {
        return language() == SilhouetteLanguage.RU ? "Силуэт появился." : "Silhouette spawned.";
    }

    public static String commandReset() {
        return language() == SilhouetteLanguage.RU ? "Состояние ужаса сброшено." : "Horror state reset.";
    }

    public static String commandFearSet(int value) {
        return language() == SilhouetteLanguage.RU
            ? String.format(Locale.ROOT, "Страх установлен на %s.", value)
            : String.format(Locale.ROOT, "Fear set to %s.", value);
    }

    public static String commandPhaseSet(String phase) {
        return language() == SilhouetteLanguage.RU
            ? String.format(Locale.ROOT, "Фаза установлена: %s.", phase)
            : String.format(Locale.ROOT, "Phase set to %s.", phase);
    }

    public static String commandStatus(String phase, int fear, int phaseTicks) {
        return language() == SilhouetteLanguage.RU
            ? String.format(Locale.ROOT, "Фаза %s, страх %s, тики фазы %s.", phase, fear, phaseTicks)
            : String.format(Locale.ROOT, "Phase %s, fear %s, phase ticks %s.", phase, fear, phaseTicks);
    }

    public static String commandUnknownPhase(String raw) {
        return language() == SilhouetteLanguage.RU
            ? String.format(Locale.ROOT, "Неизвестная фаза: %s.", raw)
            : String.format(Locale.ROOT, "Unknown phase: %s.", raw);
    }

    public static String commandPlainOpened() {
        return language() == SilhouetteLanguage.RU ? "Ложная равнина открыта." : "Silhouette plain realm opened.";
    }

    public static String phaseInvitationAccepted() {
        return language() == SilhouetteLanguage.RU ? "Приглашение принято." : "The invitation has been accepted.";
    }

    public static String phaseSomethingKeepsWatching() {
        return language() == SilhouetteLanguage.RU ? "Что-то продолжает смотреть издалека." : "Something keeps watching from far away.";
    }

    public static String phaseItStartsBuilding() {
        return language() == SilhouetteLanguage.RU ? "Оно начинает выстраивать дистанцию." : "It starts building the distance.";
    }

    public static String phaseShapeStartsSpeaking() {
        return language() == SilhouetteLanguage.RU ? "Фигура вдалеке начинает говорить." : "The shape in the distance starts speaking.";
    }

    public static String phaseTheHouseWentSilent() {
        return language() == SilhouetteLanguage.RU ? "Дом замолчал." : "The house went silent.";
    }

    public static String phaseRoleSwapComplete() {
        return language() == SilhouetteLanguage.RU ? "[System]: Смена роли завершена." : "[System]: Role swap complete.";
    }

    public static String sleepYouWakeInSilence() {
        return language() == SilhouetteLanguage.RU ? "Вы просыпаетесь в тишине." : "You wake in silence.";
    }

    public static String sleepHouseStopsAnswering() {
        return language() == SilhouetteLanguage.RU ? "Дом перестаёт отвечать." : "The house stops answering.";
    }

    public static String worldFalseHorizonHouse() {
        return language() == SilhouetteLanguage.RU ? "Открывается ложный горизонт. Идите к дому и слушайте." : "A false horizon opens. Go to the house and listen.";
    }

    public static String worldFalseHorizonTree() {
        return language() == SilhouetteLanguage.RU ? "Открывается ложный горизонт. Следуйте за одиноким деревом." : "A false horizon opens. Follow the lonely tree.";
    }

    public static String worldDoNotSleepHouse() {
        return language() == SilhouetteLanguage.RU
            ? "Не спите в кровати. Если дом заговорит, слушайте. Уходите до того, как солнце станет красным."
            : "Do not sleep in the bed. If the house speaks, obey it. Leave before the sun turns red.";
    }

    public static String worldDoNotSleepTree() {
        return language() == SilhouetteLanguage.RU
            ? "Не спите в кровати. Следуйте за деревом. Не оборачивайтесь."
            : "Do not sleep in the bed. Follow the tree. Do not look back.";
    }

    public static String worldPlainFoldsYouBack() {
        return language() == SilhouetteLanguage.RU ? "Равнина складывает вас назад, прежде чем вы успеваете дойти до края." : "The plain folds you back before the edge can be crossed.";
    }

    public static String worldHouseWhisper() {
        return language() == SilhouetteLanguage.RU
            ? "Внутри дома Силуэт шепчет: больше не спите в кровати-приглашении, не отвечайте на мерцание света и уходите до повторения утра."
            : "Inside the house, the Silhouette whispers: do not sleep in the invitation bed again, do not answer when the lights flicker, and leave before morning repeats.";
    }

    public static String worldTreeSays() {
        return language() == SilhouetteLanguage.RU
            ? "Дерево говорит идти дальше и никогда не спать дважды в одном месте."
            : "The tree says to keep moving and never sleep twice in the same place.";
    }

    public static String worldASecretDoorOpens() {
        return language() == SilhouetteLanguage.RU ? "Где-то открывается другая дверь." : "A door opens somewhere else.";
    }

    public static String systemIntegrityWarning() {
        return language() == SilhouetteLanguage.RU
            ? "[System]: Проверка целостности мира нестабильна."
            : "[System]: World integrity check is unstable.";
    }

    public static String systemResynchronizing() {
        return language() == SilhouetteLanguage.RU
            ? "[System]: Синхронизация окружения..."
            : "[System]: Resynchronizing environment...";
    }

    public static String systemReturnSequence() {
        return language() == SilhouetteLanguage.RU
            ? "[System]: Запуск возврата в исходный мир."
            : "[System]: Returning to the original world.";
    }

    public static String systemTeleportComplete() {
        return language() == SilhouetteLanguage.RU
            ? "[System]: Возврат завершён."
            : "[System]: Return complete.";
    }

    private static SilhouetteLanguage language() {
        return SilhouetteConfig.language();
    }
}
