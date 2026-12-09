package cn.cheers.x.module.dynamicbusiness.controller.admin.operation.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Schema(description = "新建或修改业务操作定义")
@Data
public class BusinessOperationDefinitionSaveReqVO {

    @NotBlank
    private String entityTypeCode;
    @NotBlank
    private String operationCode;
    @NotBlank
    private String operationName;
    private String stateField;
    private String fromStates;
    private String toState;
    private String editableFields;
    private String extraInputs;
    private String criteria;
    private String effects;
    private String logTemplate;
    private String pageCodes;
    private String pageAction;
    private Integer sortNo;
    /** 这条操作挂在哪个共用形状上。本目录自己的操作留空。 */
    private String sharedShapeCode;
    /** 只对默认「删除」行：空=打删除标记；physical=从库里删掉这一行。 */
    private String deleteMode;
}
