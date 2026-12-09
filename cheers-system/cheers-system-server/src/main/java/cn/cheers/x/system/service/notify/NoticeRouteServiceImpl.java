package cn.cheers.x.system.service.notify;

import cn.cheers.x.framework.common.enums.CommonStatusEnum;
import cn.cheers.x.framework.common.exception.ServiceException;
import cn.cheers.x.framework.common.pojo.PageParam;
import cn.cheers.x.system.api.notify.NoticeChannels;
import cn.cheers.x.system.controller.admin.mail.vo.template.MailTemplatePageReqVO;
import cn.cheers.x.system.controller.admin.notify.vo.route.NoticeRouteRespVO;
import cn.cheers.x.system.controller.admin.notify.vo.route.NoticeRouteSaveReqVO;
import cn.cheers.x.system.controller.admin.notify.vo.route.NoticeTemplateOptionRespVO;
import cn.cheers.x.system.controller.admin.notify.vo.template.NotifyTemplatePageReqVO;
import cn.cheers.x.system.controller.admin.sms.vo.template.SmsTemplatePageReqVO;
import cn.cheers.x.system.dal.dataobject.mail.MailTemplateDO;
import cn.cheers.x.system.dal.dataobject.notify.NoticeRouteDO;
import cn.cheers.x.system.dal.dataobject.notify.NotifyTemplateDO;
import cn.cheers.x.system.dal.dataobject.sms.SmsTemplateDO;
import cn.cheers.x.system.dal.mysql.notify.NoticeRouteMapper;
import cn.cheers.x.system.service.mail.MailTemplateService;
import cn.cheers.x.system.service.sms.SmsTemplateService;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * 写入和读取业务通知方式。
 * 权威是 system_notice_route。模板必须已经存在，这里不创建模板。
 */
@Service
public class NoticeRouteServiceImpl implements NoticeRouteService {

    private static final Set<String> CHANNELS = Set.of(NoticeChannels.INBOX, NoticeChannels.MAIL, NoticeChannels.SMS);

    @Resource
    private NoticeRouteMapper noticeRouteMapper;
    @Resource
    private NotifyTemplateService notifyTemplateService;
    @Resource
    private MailTemplateService mailTemplateService;
    @Resource
    private SmsTemplateService smsTemplateService;

    @Override
    public List<NoticeRouteRespVO> list() {
        List<NoticeRouteRespVO> rows = new ArrayList<>();
        for (NoticeRouteDO route : noticeRouteMapper.selectListOrderByCode()) {
            rows.add(toResp(route));
        }
        return rows;
    }

    @Override
    public List<NoticeTemplateOptionRespVO> listTemplates(String channel) {
        String chosen = requireChannel(channel);
        List<NoticeTemplateOptionRespVO> options = new ArrayList<>();
        if (NoticeChannels.INBOX.equals(chosen)) {
            NotifyTemplatePageReqVO page = new NotifyTemplatePageReqVO();
            page.setPageSize(PageParam.PAGE_SIZE_NONE);
            for (NotifyTemplateDO template : notifyTemplateService.getNotifyTemplatePage(page).getList()) {
                addEnabled(options, template.getStatus(), template.getCode(), template.getName());
            }
            return options;
        }
        if (NoticeChannels.MAIL.equals(chosen)) {
            MailTemplatePageReqVO page = new MailTemplatePageReqVO();
            page.setPageSize(PageParam.PAGE_SIZE_NONE);
            for (MailTemplateDO template : mailTemplateService.getMailTemplatePage(page).getList()) {
                addEnabled(options, template.getStatus(), template.getCode(), template.getName());
            }
            return options;
        }
        SmsTemplatePageReqVO page = new SmsTemplatePageReqVO();
        page.setPageSize(PageParam.PAGE_SIZE_NONE);
        for (SmsTemplateDO template : smsTemplateService.getSmsTemplatePage(page).getList()) {
            addEnabled(options, template.getStatus(), template.getCode(), template.getName());
        }
        return options;
    }

    @Override
    public Long create(NoticeRouteSaveReqVO req) {
        NoticeRouteDO row = toRow(req);
        row.setId(null);
        assertTemplate(row.getChannel(), row.getTemplateCode());
        assertUnique(null, row.getNoticeCode(), row.getChannel());
        noticeRouteMapper.insert(row);
        return row.getId();
    }

    @Override
    public void update(NoticeRouteSaveReqVO req) {
        if (req.getId() == null) {
            throw new ServiceException(400, "请选择要修改的通知方式");
        }
        NoticeRouteDO current = noticeRouteMapper.selectById(req.getId());
        if (current == null) {
            throw new ServiceException(400, "这条通知方式已经不在了");
        }
        NoticeRouteDO row = toRow(req);
        row.setId(current.getId());
        assertTemplate(row.getChannel(), row.getTemplateCode());
        assertUnique(current.getId(), row.getNoticeCode(), row.getChannel());
        noticeRouteMapper.updateById(row);
    }

    @Override
    public void delete(Long id) {
        if (id == null || noticeRouteMapper.selectById(id) == null) {
            throw new ServiceException(400, "这条通知方式已经不在了");
        }
        noticeRouteMapper.deleteById(id);
    }

    private static void addEnabled(List<NoticeTemplateOptionRespVO> options, Integer status, String code, String name) {
        if (!CommonStatusEnum.ENABLE.getStatus().equals(status) || !StringUtils.hasText(code)) {
            return;
        }
        NoticeTemplateOptionRespVO option = new NoticeTemplateOptionRespVO();
        option.setCode(code.trim());
        option.setName(name == null ? "" : name);
        options.add(option);
    }

    private NoticeRouteDO toRow(NoticeRouteSaveReqVO req) {
        NoticeRouteDO row = new NoticeRouteDO();
        row.setNoticeCode(req.getNoticeCode().trim());
        row.setChannel(requireChannel(req.getChannel()));
        row.setTemplateCode(req.getTemplateCode().trim());
        if (!CommonStatusEnum.ENABLE.getStatus().equals(req.getStatus())
                && !CommonStatusEnum.DISABLE.getStatus().equals(req.getStatus())) {
            throw new ServiceException(400, "请选择开启或停用");
        }
        row.setStatus(req.getStatus());
        row.setRemark(req.getRemark() == null ? "" : req.getRemark().trim());
        return row;
    }

    private String requireChannel(String channel) {
        String chosen = channel == null ? "" : channel.trim();
        if (!CHANNELS.contains(chosen)) {
            throw new ServiceException(400, "通知方式只能是站内信、邮件或短信");
        }
        return chosen;
    }

    private void assertUnique(Long id, String noticeCode, String channel) {
        NoticeRouteDO existing = noticeRouteMapper.selectByCodeAndChannel(noticeCode, channel);
        if (existing != null && !existing.getId().equals(id)) {
            throw new ServiceException(400, "这个业务已经配置了这种通知方式");
        }
    }

    /** 模板必须已经存在并且开着。这里不新建模板。 */
    private void assertTemplate(String channel, String templateCode) {
        Integer status;
        if (NoticeChannels.INBOX.equals(channel)) {
            NotifyTemplateDO template = notifyTemplateService.getNotifyTemplateByCodeFromCache(templateCode);
            if (template == null) {
                throw new ServiceException(400, "站内信模板不存在");
            }
            status = template.getStatus();
        } else if (NoticeChannels.MAIL.equals(channel)) {
            MailTemplateDO template = mailTemplateService.getMailTemplateByCodeFromCache(templateCode);
            if (template == null) {
                throw new ServiceException(400, "邮件模板不存在");
            }
            status = template.getStatus();
        } else {
            SmsTemplateDO template = smsTemplateService.getSmsTemplateByCodeFromCache(templateCode);
            if (template == null) {
                throw new ServiceException(400, "短信模板不存在");
            }
            status = template.getStatus();
        }
        if (!CommonStatusEnum.ENABLE.getStatus().equals(status)) {
            throw new ServiceException(400, "这个模板已停用");
        }
    }

    private static NoticeRouteRespVO toResp(NoticeRouteDO route) {
        NoticeRouteRespVO row = new NoticeRouteRespVO();
        row.setId(route.getId());
        row.setNoticeCode(route.getNoticeCode());
        row.setChannel(route.getChannel());
        row.setTemplateCode(route.getTemplateCode());
        row.setStatus(route.getStatus());
        row.setRemark(route.getRemark());
        return row;
    }
}
