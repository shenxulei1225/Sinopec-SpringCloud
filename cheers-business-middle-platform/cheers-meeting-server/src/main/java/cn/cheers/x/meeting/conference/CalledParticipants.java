package cn.cheers.x.meeting.conference;

import cn.cheers.x.meeting.api.dto.VideoConferenceParticipantDTO;

import java.util.ArrayList;
import java.util.List;

/**
 * 把点过拨打的人记到已经保存的参会人上。
 *
 * 管什么：同一人员编号的每一行都改成已通知。原来没有这个人时补一行，只留编号和已通知。
 * 不管什么：不创建会议，不发站内信，不改接入号。
 */
public final class CalledParticipants {

    private CalledParticipants() {
    }

    /** 点过拨打的这个人，下次打开会议仍是已通知。 */
    public static List<VideoConferenceParticipantDTO> remember(List<VideoConferenceParticipantDTO> stored, Long personId) {
        List<VideoConferenceParticipantDTO> rows = new ArrayList<>();
        boolean found = false;
        if (stored != null) {
            for (VideoConferenceParticipantDTO source : stored) {
                VideoConferenceParticipantDTO row = copy(source);
                if (personId.equals(source.getPersonId())) {
                    row.setNotified(true);
                    found = true;
                }
                rows.add(row);
            }
        }
        if (!found) {
            VideoConferenceParticipantDTO row = new VideoConferenceParticipantDTO();
            row.setPersonId(personId);
            row.setNotified(true);
            rows.add(row);
        }
        return rows;
    }

    private static VideoConferenceParticipantDTO copy(VideoConferenceParticipantDTO source) {
        VideoConferenceParticipantDTO row = new VideoConferenceParticipantDTO();
        row.setDepartment(source.getDepartment());
        row.setPost(source.getPost());
        row.setContact(source.getContact());
        row.setPersonId(source.getPersonId());
        row.setName(source.getName());
        row.setNotified(source.getNotified());
        return row;
    }
}
