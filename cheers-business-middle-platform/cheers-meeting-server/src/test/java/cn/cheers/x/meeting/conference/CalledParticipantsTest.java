package cn.cheers.x.meeting.conference;

import cn.cheers.x.meeting.api.dto.VideoConferenceParticipantDTO;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CalledParticipantsTest {

    @Test
    void marksEveryRowOfThatPersonAndKeepsTheOthers() {
        VideoConferenceParticipantDTO first = person(9L, false);
        VideoConferenceParticipantDTO same = person(9L, false);
        VideoConferenceParticipantDTO other = person(4L, false);
        List<VideoConferenceParticipantDTO> rows = CalledParticipants.remember(List.of(first, same, other), 9L);
        assertTrue(rows.get(0).getNotified());
        assertTrue(rows.get(1).getNotified());
        assertFalse(rows.get(2).getNotified());
        assertFalse(first.getNotified());
    }

    @Test
    void addsThePersonWhenTheSavedListDoesNotHaveThem() {
        List<VideoConferenceParticipantDTO> rows = CalledParticipants.remember(List.of(), 9L);
        assertEquals(1, rows.size());
        assertEquals(9L, rows.get(0).getPersonId());
        assertTrue(rows.get(0).getNotified());
    }

    private static VideoConferenceParticipantDTO person(Long id, boolean notified) {
        VideoConferenceParticipantDTO row = new VideoConferenceParticipantDTO();
        row.setPersonId(id);
        row.setNotified(notified);
        return row;
    }
}
