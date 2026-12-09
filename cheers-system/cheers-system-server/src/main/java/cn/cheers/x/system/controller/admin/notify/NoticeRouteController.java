package cn.cheers.x.system.controller.admin.notify;

import cn.cheers.x.framework.common.pojo.CommonResult;
import cn.cheers.x.system.controller.admin.notify.vo.route.NoticeRouteRespVO;
import cn.cheers.x.system.controller.admin.notify.vo.route.NoticeRouteSaveReqVO;
import cn.cheers.x.system.controller.admin.notify.vo.route.NoticeTemplateOptionRespVO;
import cn.cheers.x.system.service.notify.NoticeRouteService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

import static cn.cheers.x.framework.common.pojo.CommonResult.success;

/**
 * 平台配置里的通知方式。页面只改配置，不在这里发信。
 */
@Tag(name = "管理后台 - 业务通知方式")
@RestController
@RequestMapping("/system/notice-route")
@Validated
public class NoticeRouteController {

    @Resource
    private NoticeRouteService noticeRouteService;

    @GetMapping("/list")
    @Operation(summary = "当前租户的业务通知方式")
    @PreAuthorize("@ss.hasPermission('system:notice-route:query')")
    public CommonResult<List<NoticeRouteRespVO>> list() {
        return success(noticeRouteService.list());
    }

    @GetMapping("/templates")
    @Operation(summary = "这一方式下可选的模板")
    @Parameter(name = "channel", description = "inbox 站内信，mail 邮件，sms 短信", required = true)
    @PreAuthorize("@ss.hasPermission('system:notice-route:query')")
    public CommonResult<List<NoticeTemplateOptionRespVO>> templates(@RequestParam("channel") String channel) {
        return success(noticeRouteService.listTemplates(channel));
    }

    @PostMapping("/create")
    @Operation(summary = "新增一种业务通知方式")
    @PreAuthorize("@ss.hasPermission('system:notice-route:update')")
    public CommonResult<Long> create(@Valid @RequestBody NoticeRouteSaveReqVO req) {
        return success(noticeRouteService.create(req));
    }

    @PutMapping("/update")
    @Operation(summary = "修改一种业务通知方式")
    @PreAuthorize("@ss.hasPermission('system:notice-route:update')")
    public CommonResult<Boolean> update(@Valid @RequestBody NoticeRouteSaveReqVO req) {
        noticeRouteService.update(req);
        return success(true);
    }

    @DeleteMapping("/delete")
    @Operation(summary = "删除一种业务通知方式")
    @PreAuthorize("@ss.hasPermission('system:notice-route:update')")
    public CommonResult<Boolean> delete(@RequestParam("id") Long id) {
        noticeRouteService.delete(id);
        return success(true);
    }
}
