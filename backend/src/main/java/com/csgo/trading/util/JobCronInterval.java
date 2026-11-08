package com.csgo.trading.util;

/**
 * 把定时任务的 Cron 换成采样间隔分钟数，并生成个人中心上的对比文案。
 * <p>
 * 只覆盖本项目后台任务常用的 Spring 六段 Cron：秒、分、时、日、月、周。
 * 分钟字段带步长时按分钟计；否则小时字段带步长时按小时计；小时为星号则视为每小时。
 * 无法识别时回到 60 分钟，与库存涨跌任务的默认周期一致。
 * </p>
 */
public final class JobCronInterval {
    private JobCronInterval() {
    }

    /**
     * 从 Cron 解析采样周期。
     * @param cron Spring 六段表达式，空或无法识别时按 60 分钟
     * @return 周期分钟数，至少为 1
     */
    public static int minutes(String cron) {
        if (cron == null || cron.isBlank()) {
            return 60;
        }
        String[] parts = cron.trim().split("\\s+");
        if (parts.length < 3) {
            return 60;
        }
        Integer minuteStep = stepOf(parts[1]);
        if (minuteStep != null) {
            return Math.max(minuteStep, 1);
        }
        Integer hourStep = stepOf(parts[2]);
        if (hourStep != null) {
            return Math.max(hourStep, 1) * 60;
        }
        if ("*".equals(parts[2])) {
            return 60;
        }
        return 60;
    }

    /**
     * 把设计周期说成「上一小时」「上2小时」或「上30分钟」。
     * @param minutes 任务配置的周期分钟数
     * @return 页面上的周期说明
     */
    public static String compareLabel(int minutes) {
        int value = minutes <= 0 ? 60 : minutes;
        if (value % 60 == 0) {
            int hours = value / 60;
            if (hours == 1) {
                return "上一小时";
            }
            return "上" + hours + "小时";
        }
        return "上" + value + "分钟";
    }

    /**
     * 生成单条涨跌消息的对比说明。
     * 实际间隔和任务周期接近时，用周期文案；差得较多时改用真实间隔，避免手动补跑仍显示成整小时。
     * @param designedMinutes 采样时任务配置的周期
     * @param actualMinutes 与上一轮快照的实际分钟差，没有上一轮时为空
     * @return 消息里使用的对比说明
     */
    public static String lineLabel(int designedMinutes, Integer actualMinutes) {
        int designed = designedMinutes <= 0 ? 60 : designedMinutes;
        if (actualMinutes == null || actualMinutes < 0) {
            return compareLabel(designed);
        }
        int tolerance = Math.max(5, designed / 5);
        if (Math.abs(actualMinutes - designed) <= tolerance) {
            return compareLabel(designed);
        }
        if (actualMinutes < 1) {
            return "上次采样（刚刚）";
        }
        return "上次采样（" + actualMinutes + "分钟前）";
    }

    /**
     * 读取字段里的步长。{@code 0/30}、{@code *}{@code /15}、{@code 5/30} 都取斜杠后面的数字。
     * @param field Cron 的分或时字段
     * @return 步长；字段没有步长时为空
     */
    private static Integer stepOf(String field) {
        if (field == null) {
            return null;
        }
        int slash = field.indexOf('/');
        if (slash < 0 || slash == field.length() - 1) {
            return null;
        }
        try {
            return Integer.parseInt(field.substring(slash + 1));
        } catch (NumberFormatException ex) {
            return null;
        }
    }
}
