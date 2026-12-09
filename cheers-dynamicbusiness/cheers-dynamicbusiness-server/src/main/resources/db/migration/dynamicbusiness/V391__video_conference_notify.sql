-- 视频会议创建后，把接入号和入会链接发给已经选定的参会人。
SET search_path TO dynamicbusiness;

INSERT INTO public.system_notify_template (
    id, name, code, nickname, content, type, params, status, remark, creator, updater, deleted
)
SELECT COALESCE((SELECT MAX(id) FROM public.system_notify_template), 0) + 1,
       '视频会议通知',
       'video_conference_called',
       '会议',
       '请参加{title}。接入号：{accessNumber}。入会链接：{joinLink}',
       2,
       '["title","accessNumber","joinLink"]',
       0,
       '视频会议创建成功后发给已经选定的参会人',
       'V391',
       'V391',
       false
WHERE NOT EXISTS (
    SELECT 1 FROM public.system_notify_template own
    WHERE own.code = 'video_conference_called' AND own.deleted = false
);
