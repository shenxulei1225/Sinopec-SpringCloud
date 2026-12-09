package cn.cheers.x.emergency.command.service;

/**
 * 下达启动指令和宣布解除这两步用的指令单文案。
 *
 * 管什么：哪一句说明算启动令，哪一句算解除令，打开时命令内容写什么。
 * 不管什么：不读事件，不写名单。
 * 禁止：用别的句子冒充这两步。
 */
public final class ResponseOrderTexts {

    public static final String START = "start";
    public static final String LIFT = "lift";

    private ResponseOrderTexts() {
    }

    /** 说明里有下达启动指令时是启动令，有宣布解除时是解除令。都没有时返回空。 */
    public static String kind(String description) {
        String text = description == null ? "" : description;
        if (text.contains("下达启动指令")) {
            return START;
        }
        if (text.contains("宣布解除")) {
            return LIFT;
        }
        return "";
    }

    /** 弹窗标题。启动令和解除令各用自己的名称。 */
    public static String title(String kind) {
        if (START.equals(kind)) {
            return "公司突发事件应急响应启动令";
        }
        if (LIFT.equals(kind)) {
            return "应急状态解除令";
        }
        return "";
    }

    /**
     * 打开时先填上的命令内容。人核对后可以改。
     * 启动写成「启动」加预案名称加这一级再加「响应」，例如启动生产安全事故综合应急预案Ⅱ级响应。
     * 预案没有名称时不编一个名字。
     */
    public static String content(String kind, String planName, String level) {
        if (START.equals(kind)) {
            return "启动" + text(planName) + grade(level) + "响应";
        }
        if (LIFT.equals(kind)) {
            return "解除应急状态";
        }
        return "";
    }

    /** 这一级在命令里的写法。I、II 写成 Ⅰ级、Ⅱ级。 */
    public static String grade(String level) {
        return switch (text(level)) {
            case "I", "Ⅰ" -> "Ⅰ级";
            case "II", "Ⅱ" -> "Ⅱ级";
            case "III", "Ⅲ" -> "Ⅲ级";
            case "IV", "Ⅳ" -> "Ⅳ级";
            case "V", "Ⅴ" -> "Ⅴ级";
            default -> {
                String value = text(level);
                if (value.isEmpty()) {
                    yield "";
                }
                yield value.endsWith("级") ? value : value + "级";
            }
        };
    }

    private static String text(String raw) {
        return raw == null ? "" : raw.trim();
    }
}
