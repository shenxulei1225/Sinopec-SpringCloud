package cn.cheers.x.emergency.command.controller.admin.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

/** 指令单下拉里的一项。人来自这起事件的指挥机构。单位来自组织架构，带上下级。 */
@Data
public class ResponseOrderOptionRespVO {

    @Schema(description = "选中后记下的文字")
    private String value;

    @Schema(description = "下拉里看到的文字")
    private String label;

    @Schema(description = "下级单位。只有组织架构树才有")
    private List<ResponseOrderOptionRespVO> children;
}
