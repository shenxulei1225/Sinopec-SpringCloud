package cn.cheers.x.device.protocolgateway.datacollection;

/**
 * 字段说明里的一行：设备报文路径、类型、是否必填，以及转成标准事件时用的转发名。
 * <p>负责：给协议合格核对提供一条说明书行。转发名有值时，网关把这一格收成标准事件上的同名字段。
 * {@code required} 为 false 且 {@code requiredWhen} 有值时，这一格平时可以空着。同一份报文里对照路径的值等于 {@code expected} 时，这一格才必填。
 * <p>不负责：写说明书、猜缺行、把设备路径交给巡检、按操作码决定哪一格必填。
 */
public record FieldDescriptionRow(
        String path,
        String type,
        String label,
        boolean required,
        String forwardName,
        RequiredWhen requiredWhen
) {

    /**
     * 条件必填。{@code path} 是同一份报文里的对照路径。{@code expected} 是要对上的值。
     * 说明书里的键名是 {@code equals}。
     */
    public record RequiredWhen(String path, Object expected) {
        public RequiredWhen {
            if (path == null || path.isBlank()) {
                throw new IllegalArgumentException("条件必填缺少对照路径");
            }
            path = path.trim();
        }
    }

    /** 只核对、不转发的一行。 */
    public FieldDescriptionRow(String path, String type, String label, boolean required) {
        this(path, type, label, required, "", null);
    }

    public FieldDescriptionRow(String path, String type, String label, boolean required, String forwardName) {
        this(path, type, label, required, forwardName, null);
    }

    public FieldDescriptionRow {
        if (path == null || path.isBlank()) {
            throw new IllegalArgumentException("字段说明缺少路径");
        }
        path = path.trim();
        type = type == null || type.isBlank() ? "string" : type.trim().toLowerCase();
        label = label == null || label.isBlank() ? path : label.trim();
        forwardName = forwardName == null ? "" : forwardName.trim();
    }
}
