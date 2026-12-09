package cn.cheers.x.module.dynamicbusiness.controller.admin.operation.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

@Schema(description = "一条记录当前可做的业务操作")
@Data
public class BusinessOperationAvailableRespVO {

    private String operationCode;
    private String operationName;
    private Boolean enabled;
    private String disabledReason;
    private List<ExtraInputRespVO> extraInputs;
    private List<EditableFieldRespVO> editableFields;
    private String toState;

    @Data
    public static class ExtraInputRespVO {
        private String code;
        private String name;
        private Boolean required;
    }

    @Data
    public static class EditableFieldRespVO {
        private String field;
        private Boolean required;
    }
}
