package cn.cheers.x.bpm.service.definition;

import cn.cheers.x.bpm.controller.admin.definition.vo.category.BpmCategorySaveReqVO;
import cn.cheers.x.bpm.dal.dataobject.definition.BpmCategoryDO;
import cn.cheers.x.bpm.dal.dataobject.definition.BpmProcessDefinitionInfoDO;
import cn.cheers.x.bpm.dal.mysql.definition.BpmProcessDefinitionInfoMapper;
import cn.cheers.x.bpm.enums.definition.BpmModelFormTypeEnum;
import cn.cheers.x.bpm.enums.definition.BpmModelTypeEnum;
import cn.cheers.x.bpm.framework.flowable.core.util.FlowableUtils;
import cn.cheers.x.framework.common.enums.CommonStatusEnum;
import cn.cheers.x.framework.tenant.core.service.TenantFrameworkService;
import cn.cheers.x.framework.tenant.core.util.TenantUtils;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.flowable.engine.RepositoryService;
import org.flowable.engine.repository.Deployment;
import org.flowable.engine.repository.ProcessDefinition;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StreamUtils;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * 启动时部署作业许可审批流程（若本租户尚无可用定义）。
 *
 * <p>管什么：classpath BPMN → Flowable 部署 → 写入 bpm_process_definition_info；缺分类时创建 work_permit。</p>
 * <p>不管什么：审批人改派（可在 BPM 管理端改模型）；业务操作何时发起。</p>
 * <p>禁止：已有 active 定义且拓展表齐全时再抬版本；BPMN 缺失时假装已部署。</p>
 */
@Component
@Order(200)
@Slf4j
public class WorkPermitAuditProcessDeployer implements ApplicationRunner {

    public static final String PROCESS_KEY = "work-permit-audit";
    public static final String PROCESS_NAME = "作业许可审批";
    public static final String CATEGORY = "work_permit";
    private static final String BPMN_PATH = "bpmn/work-permit-audit.bpmn20.xml";

    @Resource
    private RepositoryService repositoryService;
    @Resource
    private BpmProcessDefinitionInfoMapper processDefinitionInfoMapper;
    @Resource
    private BpmCategoryService bpmCategoryService;
    @Resource
    private TenantFrameworkService tenantFrameworkService;

    @Override
    public void run(ApplicationArguments args) {
        List<Long> tenantIds = tenantFrameworkService.getTenantIds();
        if (CollectionUtils.isEmpty(tenantIds)) {
            deployForCurrentTenant();
            return;
        }
        for (Long tenantId : tenantIds) {
            if (tenantId != null && tenantId > 0) {
                TenantUtils.execute(tenantId, this::deployForCurrentTenant);
            }
        }
    }

    private void deployForCurrentTenant() {
        createCategoryIfMissing();
        ProcessDefinition existing = repositoryService.createProcessDefinitionQuery()
                .processDefinitionKey(PROCESS_KEY)
                .processDefinitionTenantId(FlowableUtils.getTenantId())
                .latestVersion()
                .singleResult();
        if (existing != null && !existing.isSuspended()) {
            BpmProcessDefinitionInfoDO info =
                    processDefinitionInfoMapper.selectByProcessDefinitionId(existing.getId());
            if (info != null) {
                return;
            }
            insertInfo(existing);
            log.info("[work-permit-audit] 补写拓展表 processDefinitionId={}", existing.getId());
            return;
        }
        byte[] bpmnBytes = readBpmn();
        Deployment deploy = repositoryService.createDeployment()
                .key(PROCESS_KEY)
                .name(PROCESS_NAME)
                .category(CATEGORY)
                .addBytes(PROCESS_KEY + ".bpmn20.xml", bpmnBytes)
                .tenantId(FlowableUtils.getTenantId())
                .disableSchemaValidation()
                .deploy();
        ProcessDefinition definition = repositoryService.createProcessDefinitionQuery()
                .deploymentId(deploy.getId())
                .singleResult();
        if (definition == null) {
            throw new IllegalStateException("作业许可审批流程部署后未找到流程定义");
        }
        repositoryService.setProcessDefinitionCategory(definition.getId(), CATEGORY);
        insertInfo(definition);
        log.info("[work-permit-audit] 已部署 processDefinitionId={} tenant={}",
                definition.getId(), FlowableUtils.getTenantId());
    }

    private void insertInfo(ProcessDefinition definition) {
        if (processDefinitionInfoMapper.selectByProcessDefinitionId(definition.getId()) != null) {
            return;
        }
        BpmProcessDefinitionInfoDO info = new BpmProcessDefinitionInfoDO();
        info.setProcessDefinitionId(definition.getId());
        info.setModelType(BpmModelTypeEnum.BPMN.getType());
        info.setCategory(CATEGORY);
        info.setDescription("作业许可提交审批；通过/驳回后回调动态业务批准或驳回业务操作");
        info.setFormType(BpmModelFormTypeEnum.CUSTOM.getType());
        info.setVisible(Boolean.TRUE);
        info.setSort(0L);
        info.setAllowCancelRunningProcess(Boolean.TRUE);
        info.setAllowWithdrawTask(Boolean.FALSE);
        processDefinitionInfoMapper.insert(info);
    }

    private void createCategoryIfMissing() {
        List<BpmCategoryDO> found = bpmCategoryService.getCategoryListByCode(List.of(CATEGORY));
        if (!CollectionUtils.isEmpty(found)) {
            return;
        }
        BpmCategorySaveReqVO req = new BpmCategorySaveReqVO();
        req.setCode(CATEGORY);
        req.setName("作业许可");
        req.setDescription("作业许可审批流程分类");
        req.setStatus(CommonStatusEnum.ENABLE.getStatus());
        req.setSort(20);
        bpmCategoryService.createCategory(req);
    }

    private static byte[] readBpmn() {
        try {
            ClassPathResource resource = new ClassPathResource(BPMN_PATH);
            try (InputStream in = resource.getInputStream()) {
                String xml = StreamUtils.copyToString(in, StandardCharsets.UTF_8);
                if (xml.isBlank()) {
                    throw new IllegalStateException("BPMN 资源为空: " + BPMN_PATH);
                }
                return xml.getBytes(StandardCharsets.UTF_8);
            }
        } catch (Exception ex) {
            throw new IllegalStateException("读取作业许可审批 BPMN 失败: " + BPMN_PATH, ex);
        }
    }
}
