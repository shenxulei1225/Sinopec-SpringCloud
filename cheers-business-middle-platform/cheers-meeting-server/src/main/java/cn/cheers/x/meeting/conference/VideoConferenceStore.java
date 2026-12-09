package cn.cheers.x.meeting.conference;

import cn.cheers.x.meeting.api.dto.VideoConferenceParticipantDTO;
import cn.cheers.x.meeting.api.dto.VideoConferenceRespDTO;
import com.alibaba.fastjson2.JSON;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 视频会议的保存和按业务编号读取。
 *
 * 管什么：一场业务只留一条会议。接入号和链接原样保存。点过拨打只改参会人里的已通知。
 * 不管什么：不向钉钉创建，不补一条没有接入号的记录。
 */
@Repository
public class VideoConferenceStore {

    private final JdbcTemplate jdbc;

    public VideoConferenceStore(JdbcTemplate jdbcTemplate) {
        this.jdbc = jdbcTemplate;
    }

    /** 这一业务已经创建过的会议。没有则返回 null。 */
    public VideoConferenceRespDTO find(Long tenantId, String bizType, String bizId) {
        List<VideoConferenceRespDTO> rows = jdbc.query("""
                SELECT title, access_number, join_link, conference_password, participants, created_at
                FROM meeting.video_conference
                WHERE tenant_id = ? AND biz_type = ? AND biz_id = ? AND deleted = false
                """, (rs, row) -> {
            VideoConferenceRespDTO view = new VideoConferenceRespDTO();
            view.setTitle(rs.getString("title"));
            view.setAccessNumber(rs.getString("access_number"));
            view.setJoinLink(rs.getString("join_link"));
            view.setPassword(rs.getString("conference_password"));
            view.setParticipants(JSON.parseArray(rs.getString("participants"), VideoConferenceParticipantDTO.class));
            Timestamp created = rs.getTimestamp("created_at");
            view.setCreatedAt(created == null ? null : created.toLocalDateTime());
            return view;
        }, tenantId, bizType, bizId);
        return rows.isEmpty() ? null : rows.get(0);
    }

    /**
     * 只改这场已经保存的参会人。接入号和链接不动。
     * 调用前这场会议必须已经存在。
     */
    public int replaceParticipants(Long tenantId, String bizType, String bizId, List<VideoConferenceParticipantDTO> participants) {
        return jdbc.update("""
                UPDATE meeting.video_conference
                SET participants = ?::jsonb
                WHERE tenant_id = ? AND biz_type = ? AND biz_id = ? AND deleted = false
                """,
                JSON.toJSONString(participants),
                tenantId,
                bizType,
                bizId);
    }

    /** 写入钉钉已经返回的那场会议。调用前必须已有接入号和链接。 */
    public void insert(Long tenantId, String bizType, String bizId, VideoConferenceRespDTO meeting) {
        jdbc.update("""
                INSERT INTO meeting.video_conference
                    (tenant_id, biz_type, biz_id, title, access_number, join_link, conference_password, participants, created_at)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?::jsonb, ?)
                """,
                tenantId,
                bizType,
                bizId,
                meeting.getTitle(),
                meeting.getAccessNumber(),
                meeting.getJoinLink(),
                meeting.getPassword(),
                JSON.toJSONString(meeting.getParticipants()),
                Timestamp.valueOf(meeting.getCreatedAt() == null ? LocalDateTime.now().withNano(0) : meeting.getCreatedAt()));
    }
}
