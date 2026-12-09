-- 补在同一职务上的第二个人，不是又一位正式任命，也不是生病、调拨时的代理。
-- 只解除职务担任。账号留着，避免别处已经引用这个人时丢记录。
SET search_path TO dynamicbusiness;

UPDATE dynamicbusiness.dynamic_duty_post_user AS assigned
SET deleted = true,
    updater = 'V440',
    update_time = CURRENT_TIMESTAMP
FROM dynamicbusiness.ent_user_account_t1 AS person
WHERE assigned.user_id = person.id
  AND assigned.deleted = false
  AND assigned.creator = 'V398'
  AND person.code LIKE 'plan-holder-b-%';
