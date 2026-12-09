package cn.cheers.x.system.service.notify;

import cn.cheers.x.system.controller.admin.notify.vo.route.NoticeRouteRespVO;
import cn.cheers.x.system.controller.admin.notify.vo.route.NoticeRouteSaveReqVO;
import cn.cheers.x.system.controller.admin.notify.vo.route.NoticeTemplateOptionRespVO;

import java.util.List;

/**
 * 平台配置里的业务通知方式。
 * 管什么：当前租户为某个业务开启站内信、邮件或短信，并指定这一方式的模板。
 * 不管什么：真正把信发出去。发送只读已经保存的行。
 * 禁止：保存时发现没有模板就新建一份。
 */
public interface NoticeRouteService {

    /** 当前租户已经保存的通知方式。 */
    List<NoticeRouteRespVO> list();

    /** 这一方式下已经开启的模板，供页面选择。没有就返回空，不新建。 */
    List<NoticeTemplateOptionRespVO> listTemplates(String channel);

    /** 新增一条。同一业务同一种方式只能有一条。 */
    Long create(NoticeRouteSaveReqVO req);

    /** 修改这一条的业务、方式、模板或开关。 */
    void update(NoticeRouteSaveReqVO req);

    /** 删掉这一条。之后这个业务不再走这种方式。 */
    void delete(Long id);
}
