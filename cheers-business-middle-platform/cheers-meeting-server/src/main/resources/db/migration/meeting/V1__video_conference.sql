CREATE TABLE meeting.video_conference (
    id          bigserial PRIMARY KEY,
    tenant_id   bigint       NOT NULL,
    biz_type    varchar(64)  NOT NULL,
    biz_id      varchar(64)  NOT NULL,
    title       varchar(200) NOT NULL,
    access_number varchar(128) NOT NULL,
    join_link   varchar(500) NOT NULL,
    conference_password varchar(64),
    participants jsonb       NOT NULL,
    created_at  timestamp    NOT NULL,
    deleted     boolean      NOT NULL DEFAULT false,
    CONSTRAINT video_conference_biz_uk UNIQUE (tenant_id, biz_type, biz_id)
);

COMMENT ON TABLE meeting.video_conference IS '视频会议系统返回的一场会议。接入号和入会链接只在创建成功后写入。';
COMMENT ON COLUMN meeting.video_conference.access_number IS '视频会议系统返回的接入号。';
COMMENT ON COLUMN meeting.video_conference.join_link IS '视频会议系统返回的入会链接。';
COMMENT ON COLUMN meeting.video_conference.participants IS '参会人。含部门、职务、人员编号和是否已通知。';
