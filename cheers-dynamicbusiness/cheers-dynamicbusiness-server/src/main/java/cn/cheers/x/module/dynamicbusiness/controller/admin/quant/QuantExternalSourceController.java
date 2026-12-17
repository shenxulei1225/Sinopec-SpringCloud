package cn.cheers.x.module.dynamicbusiness.controller.admin.quant;

import cn.cheers.x.framework.common.pojo.CommonResult;
import cn.cheers.x.module.dynamicbusiness.controller.admin.quant.vo.QuantExternalSourceRespVO;
import cn.cheers.x.module.dynamicbusiness.controller.admin.quant.vo.QuantExternalSourceSaveReqVO;
import cn.cheers.x.module.dynamicbusiness.dal.dataobject.quant.QuantExternalSourceDO;
import cn.cheers.x.module.dynamicbusiness.service.quant.QuantExternalSourceService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static cn.cheers.x.framework.common.pojo.CommonResult.success;

/**
 * 量化选股顶栏「数据源」。
 * 负责：列出本租户的外部数据源，并保存名称、启用和令牌。
 * 不管什么：不读取邮箱账号，不在这里采集行情或财报。
 * 禁止：把令牌原文放进响应。
 */
@Tag(name = "管理后台 - 量化选股数据源")
@RestController
@RequestMapping("/dynamicbusiness/quant-external-source")
@Validated
public class QuantExternalSourceController {

    @Resource
    private QuantExternalSourceService quantExternalSourceService;

    @GetMapping("/list")
    @Operation(summary = "列出本租户的外部数据源")
    @PreAuthorize("@pageAccess.allow('quant-data-source', 'view')")
    public CommonResult<List<QuantExternalSourceRespVO>> list() {
        List<QuantExternalSourceRespVO> rows = new ArrayList<>();
        for (QuantExternalSourceDO source : quantExternalSourceService.list()) {
            QuantExternalSourceRespVO row = new QuantExternalSourceRespVO();
            row.setId(source.getId());
            row.setName(source.getName());
            row.setEnabled(source.getEnabled());
            row.setConfiguredSecrets(quantExternalSourceService.configuredSecretNames(source));
            rows.add(row);
        }
        return success(rows);
    }

    @PutMapping("/save")
    @Operation(summary = "保存一个外部数据源")
    @PreAuthorize("@pageAccess.allow('quant-data-source', 'view')")
    public CommonResult<Boolean> save(@Valid @RequestBody QuantExternalSourceSaveReqVO reqVO) {
        Map<String, String> secrets = new LinkedHashMap<>();
        if (reqVO.getSecrets() != null) {
            for (QuantExternalSourceSaveReqVO.SecretSlot slot : reqVO.getSecrets()) {
                if (slot == null || slot.getName() == null) {
                    continue;
                }
                secrets.put(slot.getName(), slot.getValue());
            }
        }
        quantExternalSourceService.save(reqVO.getName(), Boolean.TRUE.equals(reqVO.getEnabled()), secrets);
        return success(true);
    }
}
