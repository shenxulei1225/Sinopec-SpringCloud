package cn.cheers.x.system.dal.mysql.notify;

import cn.cheers.x.framework.common.enums.CommonStatusEnum;
import cn.cheers.x.framework.mybatis.core.mapper.BaseMapperX;
import cn.cheers.x.framework.mybatis.core.query.LambdaQueryWrapperX;
import cn.cheers.x.system.dal.dataobject.notify.NoticeRouteDO;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

/**
 * 读取某个业务已经开启的通知方式。只读配置，不补配置。
 */
@Mapper
public interface NoticeRouteMapper extends BaseMapperX<NoticeRouteDO> {

    default List<NoticeRouteDO> selectEnabled(String noticeCode) {
        return selectList(new LambdaQueryWrapperX<NoticeRouteDO>()
                .eq(NoticeRouteDO::getNoticeCode, noticeCode)
                .eq(NoticeRouteDO::getStatus, CommonStatusEnum.ENABLE.getStatus())
                .orderByAsc(NoticeRouteDO::getId));
    }

    default List<NoticeRouteDO> selectListOrderByCode() {
        return selectList(new LambdaQueryWrapperX<NoticeRouteDO>()
                .orderByAsc(NoticeRouteDO::getNoticeCode)
                .orderByAsc(NoticeRouteDO::getId));
    }

    default NoticeRouteDO selectByCodeAndChannel(String noticeCode, String channel) {
        return selectOne(new LambdaQueryWrapperX<NoticeRouteDO>()
                .eq(NoticeRouteDO::getNoticeCode, noticeCode)
                .eq(NoticeRouteDO::getChannel, channel));
    }
}
