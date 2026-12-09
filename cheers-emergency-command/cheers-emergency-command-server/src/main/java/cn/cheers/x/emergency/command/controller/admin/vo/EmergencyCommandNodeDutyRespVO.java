package cn.cheers.x.emergency.command.controller.admin.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * 一个节点和它已经建好的职务。
 * kind 是小组或部门。repeatable 为 true 时，预案上这个职务可以加多条。
 */
@Schema(description = "应急指挥节点职务")
@Data
public class EmergencyCommandNodeDutyRespVO {

    private Long id;
    private String kind;
    private String name;
    /** 这个小组或办公室出现在哪些预案里 */
    private List<Long> planIds = new ArrayList<>();
    private List<Duty> duties = new ArrayList<>();

    @Data
    public static class Duty {
        private Long id;
        private String name;
        private Boolean repeatable;
    }
}
