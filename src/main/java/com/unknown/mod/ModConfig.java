package com.unknown.mod;

import net.minecraftforge.common.config.Configuration;
import net.minecraftforge.common.config.Property;

import java.io.File;

/**
 * Настройки UNKNOWN. Значения по умолчанию сохраняют баланс первой версии.
 */
public final class ModConfig {

    private static Configuration config;

    public static boolean mysteryEnabled = true;
    public static boolean anomaliesEnabled = true;

    public static boolean watcherEnabled = true;
    public static boolean maskedGirlEnabled = true;
    public static boolean relicEnabled = true;
    public static boolean relicForceEnable = false;
    public static int relicIntroDelayMinMinutes = 5;
    public static int relicIntroDelayMaxMinutes = 8;
    public static boolean relicChatEnabled = true;
    public static String relicApiEndpoint = "https://api.openai.com/v1/chat/completions";
    public static String relicApiModel = "gpt-4o-mini";
    public static String relicApiKey = "";
    public static boolean relicTunnelsEnabled = true;
    public static boolean relicEntityEnabled = true;
    public static boolean relicVisualAnomaliesEnabled = true;
    public static boolean relicEchoEventsEnabled = true;
    public static boolean deleteWorldOnDeath = false;

    public static boolean signAnomaly = true;
    public static boolean torchAnomaly = true;
    public static boolean creepyNoiseAnomaly = true;
    public static boolean footstepsAnomaly = true;
    public static boolean lonelyBlockAnomaly = true;
    public static boolean presenceTraceAnomaly = true;
    public static boolean openDoorAnomaly = true;
    public static boolean animalBehaviorAnomaly = true;
    public static boolean animalDisappearanceAnomaly = true;
    public static boolean ghastScreamAnomaly = true;

    public static int mysteryStartDay = 2;
    public static int daysPerMysteryLevel = 1;
    public static int maxMysteryLevel = 6;

    public static double anomalyCooldownMultiplier = 1.0D;
    public static double anomalyChanceMultiplier = 1.0D;
    public static double watcherCooldownMultiplier = 1.0D;
    public static double watcherChanceMultiplier = 1.0D;
    public static double watcherDistanceMultiplier = 1.0D;

    public static int watcherMinLifetimeSeconds = 15;
    public static int watcherMaxLifetimeSeconds = 90;

    private ModConfig() {
    }

    public static void load(File file) {
        config = new Configuration(file);
        config.load();
        syncFromConfig();
    }

    public static Configuration getConfig() {
        return config;
    }

    /**
     * Принудительно сохраняет изменения из GUI и обновляет runtime-поля.
     */
    public static void saveAndSync() {
        if (config == null) return;
        config.save();
        syncFromConfig();
    }

    private static void syncFromConfig() {
        if (config == null) return;

        String general = "general";
        mysteryEnabled = config.get(general, "mysteryEnabled", true,
                "Включает общую систему постепенного появления мистики.").getBoolean(true);
        anomaliesEnabled = config.get(general, "anomaliesEnabled", true,
                "Глобально включает или отключает все случайные аномалии.").getBoolean(true);

        String characters = "characters";
        watcherEnabled = config.get(characters, "watcherEnabled", true,
                "Разрешает появление и существование Наблюдателя.").getBoolean(true);
        maskedGirlEnabled = config.get(characters, "maskedGirlEnabled", true,
                "Разрешает активацию ритуала и появление девушки в маске.").getBoolean(true);

        String relic = "relic";
        relicEnabled = config.get(relic, "enabled", true,
                "Включает систему The Relic.").getBoolean(true);
        relicForceEnable = config.get(relic, "forceEnable", false,
                "Принудительно включает The Relic в любом мире, если автоматическое определение старого сохранения не сработало.").getBoolean(false);
        relicIntroDelayMinMinutes = config.get(relic, "introDelayMinMinutes", 5,
                "Минимальная задержка до сообщения о подключении неизвестного игрока (минуты).", 1, 60).getInt(5);
        relicIntroDelayMaxMinutes = config.get(relic, "introDelayMaxMinutes", 8,
                "Максимальная задержка до сообщения о подключении неизвестного игрока (минуты).", 1, 90).getInt(8);
        if (relicIntroDelayMaxMinutes < relicIntroDelayMinMinutes) {
            relicIntroDelayMaxMinutes = relicIntroDelayMinMinutes;
        }
        relicChatEnabled = config.get(relic, "chatEnabled", true,
                "Разрешает The Relic отвечать через внешний языковой API. Для работы нужен ключ API.").getBoolean(true);
        relicApiEndpoint = config.get(relic, "apiEndpoint", "https://api.openai.com/v1/chat/completions",
                "OpenAI-совместимый адрес Chat Completions API.").getString();
        relicApiModel = config.get(relic, "apiModel", "gpt-4o-mini",
                "Название модели для генерации ответов.").getString();
        relicApiKey = config.get(relic, "apiKey", "",
                "Локальный API-ключ. Не публикуйте config-файл и не отправляйте его в GitHub.").getString();
        relicTunnelsEnabled = config.get(relic, "tunnelsEnabled", true,
                "Разрешает генерацию длинных тоннелей в горах.").getBoolean(true);
        relicEntityEnabled = config.get(relic, "entityEnabled", true,
                "Разрешает появление сущности The Relic.").getBoolean(true);
        relicVisualAnomaliesEnabled = config.get(relic, "visualAnomaliesEnabled", true,
                "Разрешает небольшие визуальные аномалии после появления UnknownPlayer.").getBoolean(true);
        relicEchoEventsEnabled = config.get(relic, "echoEventsEnabled", true,
                "Разрешает крупные события с копиями старых построек.").getBoolean(true);
        deleteWorldOnDeath = config.get(characters, "deleteWorldOnDeath", false,
                "ВНИМАНИЕ: безвозвратно удаляет текущий одиночный мир и завершает игру, если игрока убивает Девушка в маске. Резервную копию нужно сделать заранее.")
                .getBoolean(false);

        String anomalies = "anomalies";
        signAnomaly = getBoolean(anomalies, "signs", true, "Появление загадочных табличек.");
        torchAnomaly = getBoolean(anomalies, "torches", true, "Появление и исчезновение факелов.");
        creepyNoiseAnomaly = getBoolean(anomalies, "creepyNoise", true, "Случайные тревожные звуки.");
        footstepsAnomaly = getBoolean(anomalies, "footsteps", true, "Ложные шаги поблизости.");
        lonelyBlockAnomaly = getBoolean(anomalies, "lonelyBlocks", true, "Появление одиноких блоков.");
        presenceTraceAnomaly = getBoolean(anomalies, "presenceTraces", true, "Появление небольших следов присутствия.");
        openDoorAnomaly = getBoolean(anomalies, "openDoors", true, "Самопроизвольное открытие дверей.");
        animalBehaviorAnomaly = getBoolean(anomalies, "animalBehavior", true, "Странное поведение мирных животных.");
        animalDisappearanceAnomaly = getBoolean(anomalies, "animalDisappearance", true, "Бесследное исчезновение животных.");
        ghastScreamAnomaly = getBoolean(anomalies, "distantGhastScream", true, "Далёкий крик гаста без появления самого гаста.");

        String progression = "progression";
        mysteryStartDay = config.get(progression, "startDay", 2,
                "Игровой день, начиная с которого начинается мистика.", 1, 1000).getInt(2);
        daysPerMysteryLevel = config.get(progression, "daysPerLevel", 1,
                "Количество игровых дней на повышение одного уровня мистики.", 1, 100).getInt(1);
        maxMysteryLevel = config.get(progression, "maxLevel", 6,
                "Максимальный уровень мистики (от 1 до 6).", 1, 6).getInt(6);

        String frequency = "frequency";
        anomalyCooldownMultiplier = getMultiplier(frequency, "anomalyCooldownMultiplier",
                "Множитель частоты проверок аномалий. Больше 1 — чаще.");
        anomalyChanceMultiplier = getMultiplier(frequency, "anomalyChanceMultiplier",
                "Множитель шанса срабатывания аномалии.");
        watcherCooldownMultiplier = getMultiplier(frequency, "watcherCooldownMultiplier",
                "Множитель частоты проверок появления Наблюдателя. Больше 1 — чаще.");
        watcherChanceMultiplier = getMultiplier(frequency, "watcherChanceMultiplier",
                "Множитель шанса появления Наблюдателя.");
        watcherDistanceMultiplier = getMultiplier(frequency, "watcherDistanceMultiplier",
                "Множитель дистанции появления и перемещения Наблюдателя.");

        String watcher = "watcher";
        Property minLifetime = config.get(watcher, "minLifetimeSeconds", 15,
                "Минимальное время существования Наблюдателя в секундах.", 1, 120);
        Property maxLifetime = config.get(watcher, "maxLifetimeSeconds", 90,
                "Максимальное время существования Наблюдателя в секундах.", 1, 180);
        watcherMinLifetimeSeconds = minLifetime.getInt(15);
        watcherMaxLifetimeSeconds = maxLifetime.getInt(90);

        // Миграция старых значений по умолчанию (8–24 сек.) на согласованные 15–90 сек.
        // Пользовательские значения не затрагиваются.
        if (watcherMinLifetimeSeconds == 8 && watcherMaxLifetimeSeconds == 24) {
            watcherMinLifetimeSeconds = 15;
            watcherMaxLifetimeSeconds = 90;
            minLifetime.set(watcherMinLifetimeSeconds);
            maxLifetime.set(watcherMaxLifetimeSeconds);
        }

        if (watcherMaxLifetimeSeconds < watcherMinLifetimeSeconds) {
            watcherMaxLifetimeSeconds = watcherMinLifetimeSeconds;
            maxLifetime.set(watcherMaxLifetimeSeconds);
        }

        if (config.hasChanged()) {
            config.save();
        }
    }

    private static boolean getBoolean(String category, String key, boolean defaultValue, String comment) {
        return config.get(category, key, defaultValue, comment).getBoolean(defaultValue);
    }

    private static double getMultiplier(String category, String key, String comment) {
        return config.get(category, key, 1.0D, comment, 0.1D, 5.0D).getDouble(1.0D);
    }
}
