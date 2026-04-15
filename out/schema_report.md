# Relayer Schema Exploration Report

## Connection

- host: `127.0.0.1`
- port: `3306`
- database: `relayer`
- user: `root`

## Highlighted Tables

### anchor_process
- rowCount: `9`
- categories: `ptc_and_proof`
- semanticHint: 链锚定/监听进度，可用于展示 relayer 在各链上的监听高度。
- columns:
  - `id` `int` key=`PRI` null=`NO`
  - `blockchain_product` `varchar(64)` key=`MUL` null=`YES`
  - `instance` `varchar(128)` key=`-` null=`YES`
  - `task` `varchar(64)` key=`-` null=`YES`
  - `tpbta_lane_key` `varchar(255)` key=`-` null=`YES`
  - `block_height` `int` key=`-` null=`YES`
  - `block_timestamp` `timestamp(3)` key=`-` null=`YES`
  - `gmt_create` `datetime` key=`-` null=`YES`
  - `gmt_modified` `datetime` key=`-` null=`YES`
- indexes:
  - `blockchain_product` seq=1 column=`blockchain_product` unique=`False`
  - `blockchain_product` seq=2 column=`instance` unique=`False`
  - `blockchain_product` seq=3 column=`task` unique=`False`
  - `PRIMARY` seq=1 column=`id` unique=`False`

### auth_msg_archive
- rowCount: `0`
- categories: `message_pool`
- semanticHint: 待人工补充语义。
- columns:
  - `id` `int` key=`PRI` null=`NO`
  - `ucp_id` `varchar(64)` key=`UNI` null=`NO`
  - `blockchain_product` `varchar(64)` key=`-` null=`YES`
  - `blockchain_id` `varchar(128)` key=`-` null=`YES`
  - `domain_name` `varchar(128)` key=`-` null=`YES`
  - `amclient_contract_address` `varchar(255)` key=`-` null=`YES`
  - `version` `int` key=`-` null=`YES`
  - `msg_sender` `varchar(64)` key=`-` null=`YES`
  - `protocol_type` `int` key=`-` null=`YES`
  - `trust_level` `int` key=`-` null=`YES`
  - `payload` `mediumblob` key=`-` null=`YES`
  - `process_state` `varchar(64)` key=`-` null=`YES`
  - `fail_count` `int` key=`-` null=`YES`
  - `ext` `mediumblob` key=`-` null=`YES`
  - `gmt_create` `datetime` key=`-` null=`YES`
  - `gmt_modified` `datetime` key=`-` null=`YES`
- indexes:
  - `PRIMARY` seq=1 column=`id` unique=`False`
  - `ucp_id` seq=1 column=`ucp_id` unique=`False`

### auth_msg_pool
- rowCount: `0`
- categories: `message_pool`
- semanticHint: 认证消息池，承载 AM 层中间态。
- columns:
  - `id` `int` key=`PRI` null=`NO`
  - `ucp_id` `varchar(64)` key=`UNI` null=`NO`
  - `blockchain_product` `varchar(64)` key=`-` null=`YES`
  - `blockchain_id` `varchar(128)` key=`-` null=`YES`
  - `domain_name` `varchar(128)` key=`MUL` null=`YES`
  - `amclient_contract_address` `varchar(255)` key=`-` null=`YES`
  - `version` `int` key=`-` null=`YES`
  - `msg_sender` `varchar(64)` key=`-` null=`YES`
  - `protocol_type` `int` key=`-` null=`YES`
  - `trust_level` `int` key=`-` null=`YES`
  - `payload` `mediumblob` key=`-` null=`YES`
  - `process_state` `varchar(64)` key=`MUL` null=`YES`
  - `fail_count` `int` key=`-` null=`YES`
  - `ext` `mediumblob` key=`-` null=`YES`
  - `gmt_create` `datetime` key=`-` null=`YES`
  - `gmt_modified` `datetime` key=`-` null=`YES`
- indexes:
  - `idx_am_pool_peek` seq=1 column=`domain_name` unique=`False`
  - `idx_am_pool_peek` seq=2 column=`trust_level` unique=`False`
  - `idx_am_pool_peek` seq=3 column=`process_state` unique=`False`
  - `idx_am_pool_peek` seq=4 column=`fail_count` unique=`False`
  - `idx_domainname_processstate` seq=1 column=`domain_name` unique=`False`
  - `idx_domainname_processstate` seq=2 column=`process_state` unique=`False`
  - `PRIMARY` seq=1 column=`id` unique=`False`
  - `state` seq=1 column=`process_state` unique=`False`
  - `ucp_id` seq=1 column=`ucp_id` unique=`False`

### bcdns_service
- rowCount: `1`
- categories: `bcdns_and_cert`
- semanticHint: 待人工补充语义。
- columns:
  - `id` `int` key=`PRI` null=`NO`
  - `domain_space` `varchar(128)` key=`UNI` null=`NO`
  - `owner_oid` `varchar(255)` key=`-` null=`NO`
  - `type` `varchar(32)` key=`-` null=`NO`
  - `state` `int` key=`-` null=`NO`
  - `properties` `blob` key=`-` null=`YES`
  - `gmt_create` `datetime` key=`-` null=`YES`
  - `gmt_modified` `datetime` key=`-` null=`YES`
- indexes:
  - `bcdns_network_id_domain_space` seq=1 column=`domain_space` unique=`False`
  - `PRIMARY` seq=1 column=`id` unique=`False`

### biz_dt_task
- rowCount: `1`
- categories: `scheduler`
- semanticHint: 业务级调度任务。
- columns:
  - `id` `int` key=`PRI` null=`NO`
  - `node_id` `varchar(64)` key=`MUL` null=`YES`
  - `task_type` `varchar(64)` key=`MUL` null=`YES`
  - `unique_key` `varchar(128)` key=`-` null=`YES`
  - `ext` `varchar(255)` key=`-` null=`YES`
  - `timeslice` `datetime(3)` key=`-` null=`YES`
  - `gmt_create` `datetime` key=`-` null=`YES`
  - `gmt_modified` `datetime` key=`-` null=`YES`
- indexes:
  - `PRIMARY` seq=1 column=`id` unique=`False`
  - `uk_task` seq=1 column=`node_id` unique=`False`
  - `uk_task` seq=2 column=`task_type` unique=`False`
  - `uk_task` seq=3 column=`unique_key` unique=`False`
  - `uk_task_type_unique_key` seq=1 column=`task_type` unique=`False`
  - `uk_task_type_unique_key` seq=2 column=`unique_key` unique=`False`

### blockchain
- rowCount: `5`
- categories: `chain_info`
- semanticHint: 物理链注册表，通常承载 blockchainId、产品类型、链侧插件上下文与合约部署状态。
- columns:
  - `id` `int` key=`PRI` null=`NO`
  - `product` `varchar(64)` key=`-` null=`YES`
  - `blockchain_id` `varchar(128)` key=`UNI` null=`YES`
  - `alias` `varchar(128)` key=`-` null=`YES`
  - `description` `varchar(2096)` key=`-` null=`YES`
  - `properties` `blob` key=`-` null=`YES`
  - `gmt_create` `datetime` key=`-` null=`YES`
  - `gmt_modified` `datetime` key=`-` null=`YES`
- indexes:
  - `PRIMARY` seq=1 column=`id` unique=`False`
  - `uk_instance` seq=1 column=`blockchain_id` unique=`False`

### blockchain_dt_task
- rowCount: `40`
- categories: `scheduler`
- semanticHint: 区块链级调度任务，用于展示 relayer 当前有哪些链上任务在跑。
- columns:
  - `id` `int` key=`PRI` null=`NO`
  - `node_id` `varchar(64)` key=`MUL` null=`YES`
  - `task_type` `varchar(64)` key=`-` null=`YES`
  - `blockchain_product` `varchar(64)` key=`-` null=`YES`
  - `blockchain_id` `varchar(128)` key=`-` null=`YES`
  - `ext` `varchar(255)` key=`-` null=`YES`
  - `timeslice` `datetime(3)` key=`-` null=`YES`
  - `gmt_create` `datetime` key=`-` null=`YES`
  - `gmt_modified` `datetime` key=`-` null=`YES`
- indexes:
  - `PRIMARY` seq=1 column=`id` unique=`False`
  - `uk_task` seq=1 column=`node_id` unique=`False`
  - `uk_task` seq=2 column=`task_type` unique=`False`
  - `uk_task` seq=3 column=`blockchain_id` unique=`False`

### bta
- rowCount: `0`
- categories: `channel_and_lane`
- semanticHint: BTA 主体信息，通道可验证锚点基础数据，若为空无法展示稳定的链路证明基础。
- columns:
  - `id` `int` key=`PRI` null=`NO`
  - `blockchain_product` `varchar(64)` key=`-` null=`YES`
  - `blockchain_id` `varchar(128)` key=`-` null=`YES`
  - `domain` `varchar(128)` key=`MUL` null=`YES`
  - `subject_version` `int` key=`-` null=`YES`
  - `ptc_oid` `varchar(255)` key=`-` null=`NO`
  - `raw_bta` `blob` key=`-` null=`YES`
  - `gmt_create` `datetime` key=`-` null=`YES`
  - `gmt_modified` `datetime` key=`-` null=`YES`
- indexes:
  - `bta_domain_version` seq=1 column=`domain` unique=`False`
  - `bta_domain_version` seq=2 column=`subject_version` unique=`False`
  - `PRIMARY` seq=1 column=`id` unique=`False`

### cross_chain_msg_acl
- rowCount: `0`
- categories: `acl`
- semanticHint: 跨链 ACL 授权规则，说明哪些 sender/receiver 域名和身份组合被允许。
- columns:
  - `id` `int` key=`PRI` null=`NO`
  - `biz_id` `varchar(64)` key=`UNI` null=`YES`
  - `owner_domain` `varchar(128)` key=`MUL` null=`YES`
  - `owner_identity` `varchar(128)` key=`-` null=`YES`
  - `owner_identity_hex` `varchar(64)` key=`-` null=`YES`
  - `grant_domain` `varchar(128)` key=`-` null=`YES`
  - `grant_identity` `varchar(128)` key=`-` null=`YES`
  - `grant_identity_hex` `varchar(64)` key=`-` null=`YES`
  - `is_deleted` `int` key=`-` null=`YES`
  - `gmt_create` `datetime` key=`-` null=`YES`
  - `gmt_modified` `datetime` key=`-` null=`YES`
- indexes:
  - `biz_id` seq=1 column=`biz_id` unique=`False`
  - `exact_valid_rules` seq=1 column=`owner_domain` unique=`False`
  - `exact_valid_rules` seq=2 column=`owner_identity_hex` unique=`False`
  - `exact_valid_rules` seq=3 column=`grant_domain` unique=`False`
  - `exact_valid_rules` seq=4 column=`grant_identity_hex` unique=`False`
  - `exact_valid_rules` seq=5 column=`is_deleted` unique=`False`
  - `PRIMARY` seq=1 column=`id` unique=`False`

### crosschain_channel
- rowCount: `0`
- categories: `channel_and_lane`
- semanticHint: 跨链通道关系表，若为空说明域间路由/通道尚未真正建成。
- columns:
  - `id` `int` key=`PRI` null=`NO`
  - `local_domain` `varchar(128)` key=`MUL` null=`YES`
  - `remote_domain` `varchar(128)` key=`-` null=`YES`
  - `relayer_node_id` `varchar(64)` key=`-` null=`YES`
  - `state` `varchar(64)` key=`-` null=`YES`
  - `gmt_create` `datetime` key=`-` null=`YES`
  - `gmt_modified` `datetime` key=`-` null=`YES`
- indexes:
  - `cc_channel_domains` seq=1 column=`local_domain` unique=`False`
  - `cc_channel_domains` seq=2 column=`remote_domain` unique=`False`
  - `PRIMARY` seq=1 column=`id` unique=`False`

### domain_cert
- rowCount: `5`
- categories: `chain_info`
- semanticHint: 逻辑域名与物理链实例映射，是 domain -> blockchainId 的第一来源。
- columns:
  - `id` `int` key=`PRI` null=`NO`
  - `domain` `varchar(128)` key=`UNI` null=`NO`
  - `blockchain_product` `varchar(64)` key=`-` null=`YES`
  - `instance` `varchar(128)` key=`-` null=`YES`
  - `subject_oid` `blob` key=`-` null=`YES`
  - `issuer_oid` `blob` key=`-` null=`YES`
  - `domain_space` `varchar(128)` key=`-` null=`YES`
  - `domain_cert` `longblob` key=`-` null=`YES`
  - `gmt_create` `datetime` key=`-` null=`YES`
  - `gmt_modified` `datetime` key=`-` null=`YES`
- indexes:
  - `domain` seq=1 column=`domain` unique=`False`
  - `PRIMARY` seq=1 column=`id` unique=`False`

### domain_cert_application
- rowCount: `2`
- categories: `bcdns_and_cert`
- semanticHint: 待人工补充语义。
- columns:
  - `id` `int` key=`PRI` null=`NO`
  - `domain` `varchar(128)` key=`UNI` null=`NO`
  - `domain_space` `varchar(128)` key=`-` null=`NO`
  - `apply_receipt` `varchar(128)` key=`-` null=`YES`
  - `state` `varchar(20)` key=`-` null=`YES`
  - `gmt_create` `datetime` key=`-` null=`YES`
  - `gmt_modified` `datetime` key=`-` null=`YES`
- indexes:
  - `domain` seq=1 column=`domain` unique=`False`
  - `PRIMARY` seq=1 column=`id` unique=`False`

### domain_space_cert
- rowCount: `1`
- categories: `bcdns_and_cert`
- semanticHint: 待人工补充语义。
- columns:
  - `id` `int` key=`PRI` null=`NO`
  - `domain_space` `varchar(128)` key=`UNI` null=`YES`
  - `parent_space` `varchar(128)` key=`-` null=`YES`
  - `owner_oid_hex` `varchar(255)` key=`MUL` null=`NO`
  - `description` `varchar(128)` key=`-` null=`YES`
  - `domain_space_cert` `longblob` key=`-` null=`YES`
  - `gmt_create` `datetime` key=`-` null=`YES`
  - `gmt_modified` `datetime` key=`-` null=`YES`
- indexes:
  - `domain_space` seq=1 column=`domain_space` unique=`False`
  - `domain_space_cert_owner_oid_hex` seq=1 column=`owner_oid_hex` unique=`False`
  - `PRIMARY` seq=1 column=`id` unique=`False`

### dt_active_node
- rowCount: `1`
- categories: `chain_info`
- semanticHint: 待人工补充语义。
- columns:
  - `id` `int` key=`PRI` null=`NO`
  - `node_id` `varchar(64)` key=`UNI` null=`YES`
  - `node_ip` `varchar(64)` key=`-` null=`YES`
  - `state` `varchar(64)` key=`-` null=`YES`
  - `last_active_time` `datetime(3)` key=`-` null=`YES`
  - `gmt_create` `datetime` key=`-` null=`YES`
  - `gmt_modified` `datetime` key=`-` null=`YES`
- indexes:
  - `PRIMARY` seq=1 column=`id` unique=`False`
  - `uk_node` seq=1 column=`node_id` unique=`False`

### embedded_bcdns_cert_application
- rowCount: `9`
- categories: `bcdns_and_cert`
- semanticHint: 待人工补充语义。
- columns:
  - `id` `int` key=`PRI` null=`NO`
  - `cert_type` `varchar(128)` key=`-` null=`NO`
  - `raw_csr` `longblob` key=`-` null=`NO`
  - `receipt` `varchar(128)` key=`UNI` null=`NO`
  - `state` `varchar(128)` key=`-` null=`NO`
  - `gmt_create` `datetime` key=`-` null=`YES`
  - `gmt_modified` `datetime` key=`-` null=`YES`
- indexes:
  - `ebcdns_application_receipt_uindex` seq=1 column=`receipt` unique=`False`
  - `PRIMARY` seq=1 column=`id` unique=`False`

### embedded_bcdns_domain_cert
- rowCount: `7`
- categories: `bcdns_and_cert`
- semanticHint: 待人工补充语义。
- columns:
  - `id` `int` key=`PRI` null=`NO`
  - `domain` `varchar(128)` key=`UNI` null=`NO`
  - `domain_space` `varchar(128)` key=`-` null=`YES`
  - `subject_oid` `blob` key=`-` null=`YES`
  - `issuer_oid` `blob` key=`-` null=`YES`
  - `domain_cert` `longblob` key=`-` null=`YES`
  - `gmt_create` `datetime` key=`-` null=`YES`
  - `gmt_modified` `datetime` key=`-` null=`YES`
- indexes:
  - `ebcdns_domain_cert_domain_uindex` seq=1 column=`domain` unique=`False`
  - `PRIMARY` seq=1 column=`id` unique=`False`

### embedded_bcdns_domain_router
- rowCount: `0`
- categories: `bcdns_and_cert`
- semanticHint: 待人工补充语义。
- columns:
  - `id` `int` key=`PRI` null=`NO`
  - `dest_domain` `varchar(128)` key=`UNI` null=`YES`
  - `relayer_cert_id` `varchar(128)` key=`-` null=`NO`
  - `relayer_cert` `longblob` key=`-` null=`NO`
  - `net_address_list` `varchar(255)` key=`-` null=`NO`
  - `gmt_create` `datetime` key=`-` null=`YES`
  - `gmt_modified` `datetime` key=`-` null=`YES`
- indexes:
  - `ebcdns_domain_router_dest_domain` seq=1 column=`dest_domain` unique=`False`
  - `PRIMARY` seq=1 column=`id` unique=`False`

### embedded_bcdns_domain_space_cert
- rowCount: `0`
- categories: `bcdns_and_cert`
- semanticHint: 待人工补充语义。
- columns:
  - `id` `int` key=`PRI` null=`NO`
  - `domain_space` `varchar(128)` key=`UNI` null=`YES`
  - `parent_space` `varchar(128)` key=`-` null=`YES`
  - `owner_oid_hex` `varchar(255)` key=`MUL` null=`NO`
  - `description` `varchar(128)` key=`-` null=`YES`
  - `domain_space_cert` `longblob` key=`-` null=`YES`
  - `gmt_create` `datetime` key=`-` null=`YES`
  - `gmt_modified` `datetime` key=`-` null=`YES`
- indexes:
  - `ebcdns_domain_space_cert_owner_oid_hex_uindex` seq=1 column=`owner_oid_hex` unique=`False`
  - `ebcdns_domain_space_uindex` seq=1 column=`domain_space` unique=`False`
  - `PRIMARY` seq=1 column=`id` unique=`False`

### embedded_bcdns_ptc_cert
- rowCount: `1`
- categories: `ptc_and_proof`
- semanticHint: 待人工补充语义。
- columns:
  - `id` `int` key=`PRI` null=`NO`
  - `cert_id` `varchar(128)` key=`UNI` null=`NO`
  - `subject_oid` `blob` key=`-` null=`YES`
  - `issuer_oid` `blob` key=`-` null=`YES`
  - `raw_cert` `longblob` key=`-` null=`YES`
  - `gmt_create` `datetime` key=`-` null=`YES`
  - `gmt_modified` `datetime` key=`-` null=`YES`
- indexes:
  - `ebcdns_ptc_uindex` seq=1 column=`cert_id` unique=`False`
  - `PRIMARY` seq=1 column=`id` unique=`False`

### embedded_bcdns_ptc_trust_root
- rowCount: `1`
- categories: `ptc_and_proof`
- semanticHint: 待人工补充语义。
- columns:
  - `id` `int` key=`PRI` null=`NO`
  - `ptc_oid_hex` `varchar(255)` key=`-` null=`NO`
  - `latest_verify_anchor` `bigint unsigned` key=`-` null=`YES`
  - `issuer_bcdns_domain_space` `varchar(128)` key=`-` null=`NO`
  - `network_info` `blob` key=`-` null=`YES`
  - `ptc_crosschain_cert` `blob` key=`-` null=`YES`
  - `sign_algo` `varchar(32)` key=`-` null=`NO`
  - `sig` `blob` key=`-` null=`NO`
  - `gmt_create` `datetime` key=`-` null=`YES`
  - `gmt_modified` `datetime` key=`-` null=`YES`
- indexes:
  - `PRIMARY` seq=1 column=`id` unique=`False`

### embedded_bcdns_ptc_verify_anchor
- rowCount: `1`
- categories: `ptc_and_proof`
- semanticHint: 待人工补充语义。
- columns:
  - `id` `int` key=`PRI` null=`NO`
  - `ptc_oid_hex` `varchar(255)` key=`MUL` null=`NO`
  - `version_num` `bigint unsigned` key=`-` null=`NO`
  - `anchor` `longblob` key=`-` null=`NO`
  - `gmt_create` `datetime` key=`-` null=`YES`
  - `gmt_modified` `datetime` key=`-` null=`YES`
- indexes:
  - `embedded_bcdns_ptc_va_uidx_owner_id_hex_version_num` seq=1 column=`ptc_oid_hex` unique=`False`
  - `embedded_bcdns_ptc_va_uidx_owner_id_hex_version_num` seq=2 column=`version_num` unique=`False`
  - `PRIMARY` seq=1 column=`id` unique=`False`

### embedded_bcdns_relayer_cert
- rowCount: `1`
- categories: `bcdns_and_cert`
- semanticHint: 待人工补充语义。
- columns:
  - `id` `int` key=`PRI` null=`NO`
  - `cert_id` `varchar(128)` key=`UNI` null=`NO`
  - `subject_oid` `blob` key=`-` null=`YES`
  - `issuer_oid` `blob` key=`-` null=`YES`
  - `raw_cert` `longblob` key=`-` null=`YES`
  - `gmt_create` `datetime` key=`-` null=`YES`
  - `gmt_modified` `datetime` key=`-` null=`YES`
- indexes:
  - `ebcdns_relayer_uindex` seq=1 column=`cert_id` unique=`False`
  - `PRIMARY` seq=1 column=`id` unique=`False`

### embedded_bcdns_tpbta
- rowCount: `0`
- categories: `channel_and_lane`
- semanticHint: 待人工补充语义。
- columns:
  - `id` `int` key=`PRI` null=`NO`
  - `version` `int` key=`-` null=`YES`
  - `bta_subject_version` `int` key=`-` null=`YES`
  - `sender_domain` `varchar(128)` key=`MUL` null=`NO`
  - `sender_id` `varchar(64)` key=`-` null=`YES`
  - `receiver_domain` `varchar(128)` key=`-` null=`YES`
  - `receiver_id` `varchar(64)` key=`-` null=`YES`
  - `tpbta_version` `int` key=`-` null=`YES`
  - `ptc_oid_hex` `varchar(255)` key=`-` null=`NO`
  - `ptc_verify_anchor_version` `bigint unsigned` key=`-` null=`YES`
  - `raw_tpbta` `blob` key=`-` null=`YES`
  - `gmt_create` `datetime` key=`-` null=`YES`
  - `gmt_modified` `datetime` key=`-` null=`YES`
- indexes:
  - `embedded_bcdns_tpbta_unique_key_crosschain_lane_and_version` seq=1 column=`sender_domain` unique=`False`
  - `embedded_bcdns_tpbta_unique_key_crosschain_lane_and_version` seq=2 column=`sender_id` unique=`False`
  - `embedded_bcdns_tpbta_unique_key_crosschain_lane_and_version` seq=3 column=`receiver_domain` unique=`False`
  - `embedded_bcdns_tpbta_unique_key_crosschain_lane_and_version` seq=4 column=`receiver_id` unique=`False`
  - `embedded_bcdns_tpbta_unique_key_crosschain_lane_and_version` seq=5 column=`tpbta_version` unique=`False`
  - `PRIMARY` seq=1 column=`id` unique=`False`

### mark_dt_task
- rowCount: `0`
- categories: `scheduler`
- semanticHint: 任务标记/完成态记录。
- columns:
  - `id` `int` key=`PRI` null=`NO`
  - `task_type` `int` key=`MUL` null=`NO`
  - `unique_key` `varchar(128)` key=`-` null=`YES`
  - `node_id` `varchar(64)` key=`-` null=`YES`
  - `state` `int` key=`MUL` null=`NO`
  - `end_time` `datetime(3)` key=`-` null=`YES`
  - `gmt_create` `datetime` key=`-` null=`YES`
  - `gmt_modified` `datetime` key=`-` null=`YES`
- indexes:
  - `mark_dt_task_idx1` seq=1 column=`task_type` unique=`False`
  - `mark_dt_task_idx1` seq=2 column=`unique_key` unique=`False`
  - `mark_dt_task_idx1` seq=3 column=`node_id` unique=`False`
  - `mark_dt_task_idx2` seq=1 column=`state` unique=`False`
  - `mark_dt_task_idx2` seq=2 column=`task_type` unique=`False`
  - `mark_dt_task_idx2` seq=3 column=`node_id` unique=`False`
  - `PRIMARY` seq=1 column=`id` unique=`False`

### plugin_server_objects
- rowCount: `1`
- categories: `chain_info`
- semanticHint: 插件服务节点注册表，可用于页面展示 plugin-server 地址、服务域名与支持产品。
- columns:
  - `id` `int` key=`PRI` null=`NO`
  - `ps_id` `varchar(64)` key=`UNI` null=`NO`
  - `address` `varchar(128)` key=`-` null=`NO`
  - `state` `int` key=`-` null=`NO`
  - `products_supported` `text` key=`-` null=`YES`
  - `domains_serving` `text` key=`-` null=`YES`
  - `properties` `blob` key=`-` null=`YES`
  - `gmt_create` `datetime` key=`-` null=`YES`
  - `gmt_modified` `datetime` key=`-` null=`YES`
- indexes:
  - `PRIMARY` seq=1 column=`id` unique=`False`
  - `ps_id` seq=1 column=`ps_id` unique=`False`

### ptc_service
- rowCount: `1`
- categories: `ptc_and_proof`
- semanticHint: PTC 服务注册表，可展示 PTC 服务类型、状态与配置。
- columns:
  - `id` `int` key=`PRI` null=`NO`
  - `service_id` `varchar(64)` key=`UNI` null=`NO`
  - `type` `varchar(32)` key=`-` null=`NO`
  - `owner_id_hex` `varchar(255)` key=`UNI` null=`NO`
  - `issuer_bcdns_domain_space` `varchar(128)` key=`-` null=`NO`
  - `state` `int` key=`MUL` null=`NO`
  - `ptc_cert` `blob` key=`-` null=`YES`
  - `client_config` `blob` key=`-` null=`YES`
  - `gmt_create` `datetime` key=`-` null=`YES`
  - `gmt_modified` `datetime` key=`-` null=`YES`
- indexes:
  - `owner_id_hex` seq=1 column=`owner_id_hex` unique=`False`
  - `PRIMARY` seq=1 column=`id` unique=`False`
  - `ptc_service_state_idx` seq=1 column=`state` unique=`False`
  - `service_id` seq=1 column=`service_id` unique=`False`

### ptc_trust_root
- rowCount: `1`
- categories: `ptc_and_proof`
- semanticHint: PTC 信任根。
- columns:
  - `id` `int` key=`PRI` null=`NO`
  - `ptc_service_id` `varchar(64)` key=`-` null=`YES`
  - `owner_id_hex` `varchar(255)` key=`-` null=`NO`
  - `latest_verify_anchor` `bigint unsigned` key=`-` null=`YES`
  - `issuer_bcdns_domain_space` `varchar(128)` key=`-` null=`NO`
  - `network_info` `blob` key=`-` null=`YES`
  - `ptc_crosschain_cert` `blob` key=`-` null=`YES`
  - `sign_algo` `varchar(32)` key=`-` null=`NO`
  - `sig` `blob` key=`-` null=`NO`
  - `gmt_create` `datetime` key=`-` null=`YES`
  - `gmt_modified` `datetime` key=`-` null=`YES`
- indexes:
  - `PRIMARY` seq=1 column=`id` unique=`False`

### ptc_verify_anchor
- rowCount: `1`
- categories: `ptc_and_proof`
- semanticHint: PTC 验证锚点版本。
- columns:
  - `id` `int` key=`PRI` null=`NO`
  - `ptc_service_id` `varchar(64)` key=`MUL` null=`NO`
  - `owner_id_hex` `varchar(255)` key=`MUL` null=`NO`
  - `version_num` `bigint unsigned` key=`-` null=`NO`
  - `anchor` `longblob` key=`-` null=`NO`
  - `gmt_create` `datetime` key=`-` null=`YES`
  - `gmt_modified` `datetime` key=`-` null=`YES`
- indexes:
  - `PRIMARY` seq=1 column=`id` unique=`False`
  - `ptc_va_uidx_owner_id_hex_version_num` seq=1 column=`owner_id_hex` unique=`False`
  - `ptc_va_uidx_owner_id_hex_version_num` seq=2 column=`version_num` unique=`False`
  - `ptc_va_uidx_ptc_service_id_version_num` seq=1 column=`ptc_service_id` unique=`False`
  - `ptc_va_uidx_ptc_service_id_version_num` seq=2 column=`version_num` unique=`False`

### relayer_network
- rowCount: `0`
- categories: `chain_info`
- semanticHint: 待人工补充语义。
- columns:
  - `id` `int` key=`PRI` null=`NO`
  - `network_id` `varchar(64)` key=`MUL` null=`YES`
  - `domain` `varchar(128)` key=`-` null=`YES`
  - `node_id` `varchar(64)` key=`-` null=`YES`
  - `sync_state` `varchar(64)` key=`-` null=`YES`
  - `gmt_create` `datetime` key=`-` null=`YES`
  - `gmt_modified` `datetime` key=`-` null=`YES`
- indexes:
  - `PRIMARY` seq=1 column=`id` unique=`False`
  - `uk_item` seq=1 column=`network_id` unique=`False`
  - `uk_item` seq=2 column=`domain` unique=`False`
  - `uk_item` seq=3 column=`node_id` unique=`False`

### relayer_node
- rowCount: `0`
- categories: `chain_info`
- semanticHint: 待人工补充语义。
- columns:
  - `id` `int` key=`PRI` null=`NO`
  - `node_id` `varchar(64)` key=`UNI` null=`YES`
  - `relayer_cert_id` `varchar(128)` key=`-` null=`YES`
  - `node_crosschain_cert` `blob` key=`-` null=`YES`
  - `node_sig_algo` `varchar(255)` key=`-` null=`YES`
  - `domains` `varchar(2048)` key=`-` null=`YES`
  - `endpoints` `varchar(1024)` key=`-` null=`YES`
  - `blockchain_content` `blob` key=`-` null=`YES`
  - `properties` `longblob` key=`-` null=`YES`
  - `gmt_create` `datetime` key=`-` null=`YES`
  - `gmt_modified` `datetime` key=`-` null=`YES`
- indexes:
  - `PRIMARY` seq=1 column=`id` unique=`False`
  - `uk_relayer_node` seq=1 column=`node_id` unique=`False`

### reliable_crosschain_msg_pool
- rowCount: `0`
- categories: `message_pool`
- semanticHint: 可靠重试层消息池，适合展示重试、补偿、失败原因。
- columns:
  - `id` `int` key=`PRI` null=`NO`
  - `sender_domain_name` `varchar(128)` key=`MUL` null=`NO`
  - `sender_identity` `varchar(64)` key=`-` null=`NO`
  - `receiver_domain_name` `varchar(128)` key=`-` null=`NO`
  - `receiver_identity` `varchar(64)` key=`-` null=`NO`
  - `nonce` `bigint` key=`-` null=`NO`
  - `tx_timestamp` `bigint` key=`-` null=`NO`
  - `raw_tx` `blob` key=`-` null=`NO`
  - `status` `varchar(32)` key=`-` null=`NO`
  - `original_hash` `varchar(64)` key=`-` null=`NO`
  - `current_hash` `varchar(64)` key=`-` null=`NO`
  - `error_msg` `varchar(256)` key=`-` null=`YES`
  - `retry_time` `int` key=`-` null=`NO`
  - `gmt_create` `datetime` key=`-` null=`YES`
  - `gmt_modified` `datetime` key=`-` null=`YES`
- indexes:
  - `idempotent_info` seq=1 column=`sender_domain_name` unique=`False`
  - `idempotent_info` seq=2 column=`sender_identity` unique=`False`
  - `idempotent_info` seq=3 column=`receiver_domain_name` unique=`False`
  - `idempotent_info` seq=4 column=`receiver_identity` unique=`False`
  - `idempotent_info` seq=5 column=`nonce` unique=`False`
  - `PRIMARY` seq=1 column=`id` unique=`False`

### sdp_msg_archive
- rowCount: `0`
- categories: `message_pool`
- semanticHint: 待人工补充语义。
- columns:
  - `id` `int` key=`PRI` null=`NO`
  - `auth_msg_id` `int` key=`UNI` null=`YES`
  - `version` `int` key=`-` null=`YES`
  - `message_id` `varchar(64)` key=`-` null=`YES`
  - `sender_blockchain_product` `varchar(64)` key=`-` null=`YES`
  - `sender_instance` `varchar(128)` key=`-` null=`YES`
  - `sender_domain_name` `varchar(128)` key=`-` null=`YES`
  - `sender_identity` `varchar(64)` key=`-` null=`YES`
  - `sender_amclient_contract` `varchar(255)` key=`-` null=`YES`
  - `receiver_blockchain_product` `varchar(64)` key=`-` null=`YES`
  - `receiver_instance` `varchar(128)` key=`-` null=`YES`
  - `receiver_domain_name` `varchar(128)` key=`-` null=`YES`
  - `receiver_identity` `varchar(64)` key=`-` null=`YES`
  - `receiver_amclient_contract` `varchar(255)` key=`-` null=`YES`
  - `msg_sequence` `int` key=`-` null=`YES`
  - `atomic_flag` `int` key=`-` null=`YES`
  - `nonce` `bigint` key=`-` null=`NO`
  - `timeout_measure` `int` key=`-` null=`YES`
  - `timeout` `bigint` key=`-` null=`NO`
  - `process_state` `varchar(32)` key=`-` null=`YES`
  - `tx_hash` `varchar(80)` key=`-` null=`YES`
  - `tx_success` `tinyint(1)` key=`-` null=`YES`
  - `tx_fail_reason` `varchar(255)` key=`-` null=`YES`
  - `gmt_create` `datetime` key=`-` null=`YES`
  - `gmt_modified` `datetime` key=`-` null=`YES`
- indexes:
  - `PRIMARY` seq=1 column=`id` unique=`False`
  - `sdp_archive_auth_msg_id_idx` seq=1 column=`auth_msg_id` unique=`False`

### sdp_msg_pool
- rowCount: `0`
- categories: `message_pool`
- semanticHint: SDP 业务消息池，最接近前端要展示的业务消息生命周期。
- columns:
  - `id` `int` key=`PRI` null=`NO`
  - `auth_msg_id` `int` key=`UNI` null=`YES`
  - `version` `int` key=`-` null=`YES`
  - `message_id` `varchar(64)` key=`MUL` null=`YES`
  - `sender_blockchain_product` `varchar(64)` key=`MUL` null=`YES`
  - `sender_instance` `varchar(128)` key=`-` null=`YES`
  - `sender_domain_name` `varchar(128)` key=`MUL` null=`YES`
  - `sender_identity` `varchar(64)` key=`-` null=`YES`
  - `sender_amclient_contract` `varchar(255)` key=`-` null=`YES`
  - `receiver_blockchain_product` `varchar(64)` key=`-` null=`YES`
  - `receiver_instance` `varchar(128)` key=`MUL` null=`YES`
  - `receiver_domain_name` `varchar(128)` key=`-` null=`YES`
  - `receiver_identity` `varchar(64)` key=`-` null=`YES`
  - `receiver_amclient_contract` `varchar(255)` key=`-` null=`YES`
  - `msg_sequence` `int` key=`-` null=`YES`
  - `atomic_flag` `int` key=`-` null=`YES`
  - `nonce` `bigint` key=`-` null=`NO`
  - `timeout_measure` `int` key=`-` null=`YES`
  - `timeout` `bigint` key=`-` null=`NO`
  - `process_state` `varchar(32)` key=`MUL` null=`YES`
  - `tx_hash` `varchar(80)` key=`MUL` null=`YES`
  - `tx_success` `tinyint(1)` key=`-` null=`YES`
  - `tx_fail_reason` `varchar(255)` key=`-` null=`YES`
  - `gmt_create` `datetime` key=`-` null=`YES`
  - `gmt_modified` `datetime` key=`-` null=`YES`
- indexes:
  - `idx_amsq_idempotent_info` seq=1 column=`sender_domain_name` unique=`False`
  - `idx_amsq_idempotent_info` seq=2 column=`sender_identity` unique=`False`
  - `idx_amsq_idempotent_info` seq=3 column=`receiver_domain_name` unique=`False`
  - `idx_amsq_idempotent_info` seq=4 column=`receiver_identity` unique=`False`
  - `idx_amsq_idempotent_info` seq=5 column=`nonce` unique=`False`
  - `idx_amsq_idempotent_info` seq=6 column=`msg_sequence` unique=`False`
  - `idx_message_id` seq=1 column=`message_id` unique=`False`
  - `idx_queue_tx_hash` seq=1 column=`tx_hash` unique=`False`
  - `idx_receiverinstance_processstate_receiverblockchainproduct` seq=1 column=`receiver_instance` unique=`False`
  - `idx_receiverinstance_processstate_receiverblockchainproduct` seq=2 column=`process_state` unique=`False`
  - `idx_receiverinstance_processstate_receiverblockchainproduct` seq=3 column=`receiver_blockchain_product` unique=`False`
  - `idx_sender_and_state` seq=1 column=`sender_blockchain_product` unique=`False`
  - `idx_sender_and_state` seq=2 column=`sender_instance` unique=`False`
  - `idx_sender_and_state` seq=3 column=`process_state` unique=`False`
  - `PRIMARY` seq=1 column=`id` unique=`False`
  - `state` seq=1 column=`process_state` unique=`False`
  - `uk_auth_msg_id` seq=1 column=`auth_msg_id` unique=`False`

### sdp_nonce_record
- rowCount: `0`
- categories: `message_pool`
- semanticHint: 待人工补充语义。
- columns:
  - `id` `int` key=`PRI` null=`NO`
  - `message_id` `varchar(64)` key=`MUL` null=`NO`
  - `sender_domain` `varchar(128)` key=`MUL` null=`NO`
  - `sender_identity` `varchar(64)` key=`-` null=`NO`
  - `receiver_domain` `varchar(128)` key=`-` null=`NO`
  - `receiver_identity` `varchar(64)` key=`-` null=`NO`
  - `nonce` `bigint` key=`-` null=`NO`
  - `hash_val` `varchar(64)` key=`UNI` null=`NO`
  - `gmt_create` `datetime` key=`-` null=`YES`
  - `gmt_modified` `datetime` key=`-` null=`YES`
- indexes:
  - `hash_val` seq=1 column=`hash_val` unique=`False`
  - `idx_channel` seq=1 column=`sender_domain` unique=`False`
  - `idx_channel` seq=2 column=`sender_identity` unique=`False`
  - `idx_channel` seq=3 column=`receiver_domain` unique=`False`
  - `idx_channel` seq=4 column=`receiver_identity` unique=`False`
  - `idx_channel` seq=5 column=`nonce` unique=`False`
  - `idx_message_id_nonce` seq=1 column=`message_id` unique=`False`
  - `PRIMARY` seq=1 column=`id` unique=`False`

### system_config
- rowCount: `1`
- categories: `chain_info`
- semanticHint: 待人工补充语义。
- columns:
  - `id` `int` key=`PRI` null=`NO`
  - `conf_key` `varchar(128)` key=`UNI` null=`YES`
  - `conf_value` `varchar(15000)` key=`-` null=`YES`
  - `gmt_create` `datetime` key=`-` null=`YES`
  - `gmt_modified` `datetime` key=`-` null=`YES`
- indexes:
  - `conf_key` seq=1 column=`conf_key` unique=`False`
  - `PRIMARY` seq=1 column=`id` unique=`False`

### tpbta
- rowCount: `0`
- categories: `channel_and_lane`
- semanticHint: 带 PTC 语义的 TpBTA 数据，常用于 lane 与验证锚点绑定。
- columns:
  - `id` `int` key=`PRI` null=`NO`
  - `blockchain_product` `varchar(64)` key=`-` null=`YES`
  - `blockchain_id` `varchar(128)` key=`-` null=`YES`
  - `ptc_service_id` `varchar(64)` key=`-` null=`YES`
  - `version` `int` key=`-` null=`YES`
  - `bta_subject_version` `int` key=`-` null=`YES`
  - `sender_domain` `varchar(128)` key=`MUL` null=`NO`
  - `sender_id` `varchar(64)` key=`-` null=`YES`
  - `receiver_domain` `varchar(128)` key=`-` null=`YES`
  - `receiver_id` `varchar(64)` key=`-` null=`YES`
  - `tpbta_version` `int` key=`-` null=`YES`
  - `ptc_verify_anchor_version` `bigint unsigned` key=`-` null=`YES`
  - `raw_tpbta` `blob` key=`-` null=`YES`
  - `gmt_create` `datetime` key=`-` null=`YES`
  - `gmt_modified` `datetime` key=`-` null=`YES`
- indexes:
  - `PRIMARY` seq=1 column=`id` unique=`False`
  - `tpbta_unique_key_crosschain_lane_and_version` seq=1 column=`sender_domain` unique=`False`
  - `tpbta_unique_key_crosschain_lane_and_version` seq=2 column=`sender_id` unique=`False`
  - `tpbta_unique_key_crosschain_lane_and_version` seq=3 column=`receiver_domain` unique=`False`
  - `tpbta_unique_key_crosschain_lane_and_version` seq=4 column=`receiver_id` unique=`False`
  - `tpbta_unique_key_crosschain_lane_and_version` seq=5 column=`tpbta_version` unique=`False`

### ucp_pool
- rowCount: `0`
- categories: `message_pool`
- semanticHint: 统一跨链包池，可视为统一消息/统一证明承载层。
- columns:
  - `id` `int` key=`PRI` null=`NO`
  - `ucp_id` `varchar(64)` key=`UNI` null=`NO`
  - `blockchain_product` `varchar(64)` key=`-` null=`YES`
  - `blockchain_id` `varchar(128)` key=`-` null=`YES`
  - `version` `int` key=`-` null=`YES`
  - `src_domain` `varchar(128)` key=`MUL` null=`YES`
  - `tpbta_lane_key` `varchar(255)` key=`-` null=`YES`
  - `tpbta_version` `int` key=`-` null=`YES`
  - `blockhash` `varchar(66)` key=`-` null=`YES`
  - `txhash` `varchar(66)` key=`-` null=`YES`
  - `ledger_time` `timestamp(3)` key=`-` null=`YES`
  - `udag_path` `varchar(1024)` key=`-` null=`YES`
  - `protocol_type` `int` key=`-` null=`YES`
  - `raw_message` `mediumblob` key=`-` null=`YES`
  - `ptc_oid` `varchar(255)` key=`-` null=`YES`
  - `tp_proof` `mediumblob` key=`-` null=`YES`
  - `from_network` `tinyint(1)` key=`-` null=`YES`
  - `relayer_id` `varchar(64)` key=`-` null=`YES`
  - `process_state` `varchar(64)` key=`MUL` null=`YES`
  - `gmt_create` `datetime` key=`-` null=`YES`
  - `gmt_modified` `datetime` key=`-` null=`YES`
- indexes:
  - `idx_srcdomain_processstate` seq=1 column=`src_domain` unique=`False`
  - `idx_srcdomain_processstate` seq=2 column=`process_state` unique=`False`
  - `PRIMARY` seq=1 column=`id` unique=`False`
  - `ucp_id` seq=1 column=`ucp_id` unique=`False`
  - `ucp_state` seq=1 column=`process_state` unique=`False`

### validated_consensus_state
- rowCount: `0`
- categories: `ptc_and_proof`
- semanticHint: 经过验证的共识状态，用于证明链上状态可被 PTC/Relayer 信任。
- columns:
  - `id` `int` key=`PRI` null=`NO`
  - `blockchain_product` `varchar(64)` key=`-` null=`YES`
  - `blockchain_id` `varchar(128)` key=`-` null=`YES`
  - `domain` `varchar(128)` key=`-` null=`NO`
  - `ptc_service_id` `varchar(64)` key=`MUL` null=`NO`
  - `tpbta_lane_key` `varchar(255)` key=`-` null=`NO`
  - `height` `bigint unsigned` key=`-` null=`NO`
  - `hash` `varchar(66)` key=`-` null=`NO`
  - `parent_hash` `varchar(66)` key=`-` null=`NO`
  - `state_timestamp` `timestamp(3)` key=`-` null=`NO`
  - `raw_vcs` `longblob` key=`-` null=`YES`
  - `gmt_create` `datetime` key=`-` null=`YES`
  - `gmt_modified` `datetime` key=`-` null=`YES`
- indexes:
  - `PRIMARY` seq=1 column=`id` unique=`False`
  - `vcs_uidx_domain_hash` seq=1 column=`ptc_service_id` unique=`False`
  - `vcs_uidx_domain_hash` seq=2 column=`domain` unique=`False`
  - `vcs_uidx_domain_hash` seq=3 column=`tpbta_lane_key` unique=`False`
  - `vcs_uidx_domain_hash` seq=4 column=`hash` unique=`False`
  - `vcs_uidx_domain_height` seq=1 column=`ptc_service_id` unique=`False`
  - `vcs_uidx_domain_height` seq=2 column=`domain` unique=`False`
  - `vcs_uidx_domain_height` seq=3 column=`tpbta_lane_key` unique=`False`
  - `vcs_uidx_domain_height` seq=4 column=`height` unique=`False`

## Missing Capabilities

- [HIGH] 通道层: crosschain_channel 为空，无法证明 testdomain1/testdomain2 已形成可运行的 relayer 通道。
- [HIGH] 证明锚点层: BTA/TpBTA 为空，前端无法稳定展示 lane、锚点版本、PTC 绑定关系。
- [HIGH] 统一消息层: ucp_pool 为空，无法从真实库中还原 unified cross-chain package / unified proof 生命周期。
- [HIGH] 业务消息层: sdp_msg_pool/sdp_msg_archive 为空，无法直接做 live feed、trace、heatmap。
- [MEDIUM] 认证消息层: auth_msg 池为空，AM 处理细节与中间态无法回放。
- [MEDIUM] PTC 验证结果层: validated_consensus_state 为空，说明当前未沉淀已验证共识状态，proof 展示需要额外缓存表。
