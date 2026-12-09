package cn.cheers.x.module.dynamicbusiness.controller.admin.operation.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Schema(description = "业务操作定义（配置页）")
@Data
public class BusinessOperationDefinitionRespVO {

    private Long id;
    private String entityTypeCode;
    private String operationCode;
    private String operationName;
    private String stateField;
    private String fromStates;
    private String toState;
    /** JSON 数组文本 */
    private String editableFields;
    private String extraInputs;
    private String criteria;
    private String effects;
    private String logTemplate;
    private String pageCodes;
    private String pageAction;
    private Integer sortNo;
    private String sharedShapeCode;
    /** 默认「删除」的删除方式：空=打删除标记；physical=从库里删掉这一行。 */
    private String deleteMode;
}
