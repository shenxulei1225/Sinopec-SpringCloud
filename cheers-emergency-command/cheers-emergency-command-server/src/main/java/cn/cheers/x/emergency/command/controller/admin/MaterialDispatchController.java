package cn.cheers.x.emergency.command.controller.admin;

import cn.cheers.x.emergency.command.controller.admin.vo.DispatchPlanSaveReqVO;
import cn.cheers.x.emergency.command.controller.admin.vo.DispatchStockRespVO;
import cn.cheers.x.emergency.command.controller.admin.vo.MaterialAvailableReqVO;
import cn.cheers.x.emergency.command.controller.admin.vo.MaterialLedgerRowRespVO;
import cn.cheers.x.emergency.command.controller.admin.vo.MaterialRescueMarkReqVO;
import cn.cheers.x.emergency.command.service.EmergencyCommandFields;
import cn.cheers.x.emergency.command.service.MaterialDispatchService;
import cn.cheers.x.framework.common.pojo.CommonResult;
import com.alibaba.fastjson2.JSONArray;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

import static cn.cheers.x.framework.common.pojo.CommonResult.success;

/**
 * 物资管理和这一次调拨的入口。
 *
 * <p>管什么：列出设备和站内应急资源，保存事件上的调拨清单，确认时写回原记录。
 * <p>不管什么：不按标签装车。那条出入库仍走原来的接口。
 * <p>禁止：在这里新建一本物资目录。
 */
@Tag(name = "管理后台 - 物资调拨")
@RestController
@RequestMapping("/emergency-command")
@Validated
public class MaterialDispatchController {

    @Resource
    private MaterialDispatchService materialDispatchService;

    @GetMapping("/material-ledger")
    @Operation(summary = "物资管理清单", description = "设备和站内应急资源合成一张清单。数量仍在原记录上")
    @PreAuthorize("@catalogAccess.allow('" + EmergencyCommandFields.EVENT_CATALOG + "', 'query')")
    public CommonResult<List<MaterialLedgerRowRespVO>> ledger() {
        return success(materialDispatchService.ledger());
    }

    @PutMapping("/material-ledger/rescue-mark")
    @Operation(summary = "标明设备是否用于救援", description = "写在原来的设备上。已经出库的不能改")
    @PreAuthorize("@catalogAccess.allow('" + EmergencyCommandFields.EQUIPMENT_CATALOG + "', 'update')")
    public CommonResult<Boolean> markRescue(@Valid @RequestBody MaterialRescueMarkReqVO reqVO) {
        materialDispatchService.markRescue(reqVO.getRecordId(), Boolean.TRUE.equals(reqVO.getMarked()));
        return success(true);
    }

    @PutMapping("/material-ledger/available-quantity")
    @Operation(summary = "修改站内应急资源可用数量", description = "写回原来那条。不能为负")
    @PreAuthorize("@catalogAccess.allow('" + EmergencyCommandFields.RESOURCE_CATALOG + "', 'update')")
    public CommonResult<Boolean> updateAvailable(@Valid @RequestBody MaterialAvailableReqVO reqVO) {
        materialDispatchService.updateAvailable(reqVO.getRecordId(), reqVO.getQuantity());
        return success(true);
    }

    @GetMapping("/dispatch-stocks")
    @Operation(summary = "这一次能调的存放点", description = "只含标明救援且未出库的设备，以及可用数量大于 0 的站内应急资源")
    @PreAuthorize("@catalogAccess.allow('" + EmergencyCommandFields.EVENT_CATALOG + "', 'query')")
    public CommonResult<DispatchStockRespVO> stocks(@RequestParam("eventId") String eventId) {
        return success(materialDispatchService.stocks(eventId));
    }

    @GetMapping("/dispatch-plan")
    @Operation(summary = "读取这起事件的调拨清单")
    @PreAuthorize("@catalogAccess.allow('" + EmergencyCommandFields.EVENT_CATALOG + "', 'query')")
    public CommonResult<JSONArray> plan(@RequestParam("eventId") String eventId) {
        return success(materialDispatchService.plan(eventId));
    }

    @PutMapping("/dispatch-plan")
    @Operation(summary = "保存调拨清单", description = "写在这起事件上。不扣数量。已出库的一处不能改数量")
    @PreAuthorize("@catalogAccess.allow('" + EmergencyCommandFields.EVENT_CATALOG + "', 'update')")
    public CommonResult<Boolean> savePlan(@Valid @RequestBody DispatchPlanSaveReqVO reqVO) {
        materialDispatchService.savePlan(reqVO.getEventId(), new JSONArray(reqVO.getOrders()));
        return success(true);
    }

    @PostMapping("/dispatch-confirm")
    @Operation(summary = "确认调拨", description = "设备按这一台出库。站内应急资源扣可用数量。数量不对时整批拒绝")
    @PreAuthorize("@catalogAccess.allow('" + EmergencyCommandFields.EVENT_CATALOG + "', 'update')")
    public CommonResult<Boolean> confirm(@RequestBody Map<String, String> body) {
        materialDispatchService.confirm(body == null ? "" : body.get("eventId"));
        return success(true);
    }
}
