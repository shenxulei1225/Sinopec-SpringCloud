package cn.cheers.x.meeting.conference;

import cn.cheers.x.framework.common.exception.ServiceException;
import cn.cheers.x.framework.tenant.core.context.TenantContextHolder;
import cn.cheers.x.meeting.api.dto.VideoConferenceCreateReqDTO;
import cn.cheers.x.meeting.api.dto.VideoConferenceParticipantDTO;
import cn.cheers.x.meeting.api.dto.VideoConferenceRespDTO;
import cn.cheers.x.system.api.notify.NotifyMessageSendApi;
import cn.cheers.x.system.api.notify.dto.NotifyDeliveryReqDTO;
import cn.cheers.x.system.api.notify.dto.NotifyDeliveryRespDTO;
import cn.cheers.x.system.api.notify.dto.NotifySendSingleToUserReqDTO;
import jakarta.annotation.Resource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 创建一场视频会议。
 *
 * 管什么：同一业务编号只创建一次。向钉钉要接入号和链接，再发给有人员编号的参会人。
 * 不管什么：不从预案挑选部门。
 * 禁止：钉钉没返回接入号时仍保存一场会议。
 */
@Service
public class MeetingConferenceService {

    private static final Logger log = LoggerFactory.getLogger(MeetingConferenceService.class);
    private static final String NOTIFY_TEMPLATE = "video_conference_called";

    @Resource
    private VideoConferenceStore store;
    @Resource
    private DingTalkVideoConferenceClient dingTalk;
    @Resource
    private NotifyMessageSendApi notifyMessageSendApi;

    /**
     * 创建或打开这一业务已经有的会议。已经创建过则直接返回，不再发通知。
     */
    public VideoConferenceRespDTO create(VideoConferenceCreateReqDTO request) {
        Long tenantId = TenantContextHolder.getRequiredTenantId();
        VideoConferenceRespDTO existing = store.find(tenantId, request.getBizType(), request.getBizId());
        if (existing != null) {
            return existing;
        }
        if (!StringUtils.hasText(request.getTitle())) {
            throw new ServiceException(400, "会议标题不能为空");
        }
        DingTalkVideoConferenceClient.CreatedConference created = dingTalk.create(request.getTitle().trim());
        List<VideoConferenceParticipantDTO> participants = request.getParticipants() == null
                ? List.of() : request.getParticipants();
        Map<Long, Boolean> notified = notify(participants, request.getTitle().trim(), created);
        VideoConferenceRespDTO meeting = new VideoConferenceRespDTO();
        meeting.setTitle(request.getTitle().trim());
        meeting.setAccessNumber(created.accessNumber());
        meeting.setJoinLink(created.joinLink());
        meeting.setPassword(created.password());
        meeting.setCreatedAt(LocalDateTime.now().withNano(0));
        meeting.setParticipants(participants.stream().map(person -> marked(person, notified)).toList());
        store.insert(tenantId, request.getBizType(), request.getBizId(), meeting);
        return meeting;
    }

    /**
     * 这场会议的站内信发到了谁、谁已经读过。
     * 还没发给的人补发一次。已经发出的不再发。点拨打不改变这里的结果。
     *
     * @return 人员编号到是否已读。没有发出的人不在里面
     */
    public Map<Long, Boolean> deliverMissing(String bizType, String bizId, List<VideoConferenceParticipantDTO> people) {
        Long tenantId = TenantContextHolder.getRequiredTenantId();
        VideoConferenceRespDTO stored = store.find(tenantId, bizType, bizId);
        if (stored == null || !StringUtils.hasText(stored.getAccessNumber())) {
            return Map.of();
        }
        Set<Long> ids = new LinkedHashSet<>();
        if (people != null) {
            for (VideoConferenceParticipantDTO person : people) {
                if (person.getPersonId() != null) {
                    ids.add(person.getPersonId());
                }
            }
        }
        Map<Long, Boolean> delivery = deliveryOf(stored.getAccessNumber(), ids);
        for (Long personId : ids) {
            if (!delivery.containsKey(personId)
                    && send(personId, stored.getTitle(), stored.getAccessNumber(), stored.getJoinLink())) {
                delivery.put(personId, false);
            }
        }
        return delivery;
    }

    /**
     * 把这一名参会人记为已拨打。
     * 只改已经保存的这场。不另建会议，不再发站内信，也不改变通知已发或已读。
     * 这场会议还不在时拒绝。
     */
    public void rememberCalled(String bizType, String bizId, Long personId) {
        Long tenantId = TenantContextHolder.getRequiredTenantId();
        VideoConferenceRespDTO stored = store.find(tenantId, bizType, bizId);
        if (stored == null) {
            throw new ServiceException(400, "还没有这场会议");
        }
        int updated = store.replaceParticipants(
                tenantId, bizType, bizId, CalledParticipants.remember(stored.getParticipants(), personId));
        if (updated == 0) {
            throw new ServiceException(400, "还没有这场会议");
        }
    }

    private Map<Long, Boolean> notify(
            List<VideoConferenceParticipantDTO> participants,
            String title,
            DingTalkVideoConferenceClient.CreatedConference created) {
        Map<Long, Boolean> notified = new LinkedHashMap<>();
        for (VideoConferenceParticipantDTO person : participants) {
            if (person.getPersonId() == null || notified.containsKey(person.getPersonId())) {
                continue;
            }
            notified.put(person.getPersonId(), send(person.getPersonId(), title, created.accessNumber(), created.joinLink()));
        }
        return notified;
    }

    /** 已发的人。值为 true 表示已读。接入号对不上的会议不算。 */
    private Map<Long, Boolean> deliveryOf(String accessNumber, Set<Long> userIds) {
        Map<Long, Boolean> delivery = new LinkedHashMap<>();
        if (userIds.isEmpty()) {
            return delivery;
        }
        NotifyDeliveryReqDTO request = new NotifyDeliveryReqDTO();
        request.setTemplateCode(NOTIFY_TEMPLATE);
        request.setUserIds(new ArrayList<>(userIds));
        request.setAccessNumber(accessNumber);
        List<NotifyDeliveryRespDTO> rows = notifyMessageSendApi.delivery(request).getCheckedData();
        if (rows == null) {
            return delivery;
        }
        for (NotifyDeliveryRespDTO row : rows) {
            if (row.getUserId() != null) {
                delivery.put(row.getUserId(), Boolean.TRUE.equals(row.getReadStatus()));
            }
        }
        return delivery;
    }

    private boolean send(Long personId, String title, String accessNumber, String joinLink) {
        NotifySendSingleToUserReqDTO notice = new NotifySendSingleToUserReqDTO();
        notice.setUserId(personId);
        notice.setTemplateCode(NOTIFY_TEMPLATE);
        notice.setTemplateParams(Map.of(
                "title", title == null ? "" : title,
                "accessNumber", accessNumber == null ? "" : accessNumber,
                "joinLink", joinLink == null ? "" : joinLink));
        try {
            return notifyMessageSendApi.sendSingleMessageToAdmin(notice).getCheckedData() != null;
        } catch (RuntimeException ex) {
            log.warn("视频会议通知没有发出，人员编号 {}", personId);
            return false;
        }
    }

    private static VideoConferenceParticipantDTO marked(
            VideoConferenceParticipantDTO source, Map<Long, Boolean> notified) {
        VideoConferenceParticipantDTO row = new VideoConferenceParticipantDTO();
        row.setDepartment(source.getDepartment());
        row.setPost(source.getPost());
        row.setContact(source.getContact());
        row.setPersonId(source.getPersonId());
        row.setName(source.getName());
        row.setNotified(source.getPersonId() != null && Boolean.TRUE.equals(notified.get(source.getPersonId())));
        return row;
    }
}
