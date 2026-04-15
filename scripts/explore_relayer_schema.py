#!/usr/bin/env python3
"""
Explore the local `relayer` MySQL schema and emit:
1. schema dictionary JSON
2. frontend field mapping JSON
3. markdown report

Usage:
  python3 scripts/explore_relayer_schema.py

Environment variables:
  RELAYER_DB_HOST=127.0.0.1
  RELAYER_DB_PORT=3306
  RELAYER_DB_NAME=relayer
  RELAYER_DB_USER=root
  RELAYER_DB_PASSWORD=root1234
  RELAYER_OUTPUT_DIR=./out

Dependency:
  pip install pymysql
"""

from __future__ import annotations

import csv
import json
import os
import subprocess
import sys
from collections import defaultdict
from dataclasses import dataclass
from pathlib import Path
from typing import Dict, List

HAVE_PYMYSQL = True
try:
    import pymysql
    from pymysql.cursors import DictCursor
except Exception:  # pragma: no cover
    HAVE_PYMYSQL = False


REAL_TABLES = [
    "anchor_process",
    "auth_msg_archive",
    "auth_msg_pool",
    "bcdns_service",
    "biz_dt_task",
    "blockchain",
    "blockchain_dt_task",
    "bta",
    "cross_chain_msg_acl",
    "crosschain_channel",
    "domain_cert",
    "domain_cert_application",
    "domain_space_cert",
    "dt_active_node",
    "embedded_bcdns_cert_application",
    "embedded_bcdns_domain_cert",
    "embedded_bcdns_domain_router",
    "embedded_bcdns_domain_space_cert",
    "embedded_bcdns_ptc_cert",
    "embedded_bcdns_ptc_trust_root",
    "embedded_bcdns_ptc_verify_anchor",
    "embedded_bcdns_relayer_cert",
    "embedded_bcdns_tpbta",
    "mark_dt_task",
    "plugin_server_objects",
    "ptc_service",
    "ptc_trust_root",
    "ptc_verify_anchor",
    "relayer_network",
    "relayer_node",
    "reliable_crosschain_msg_pool",
    "sdp_msg_archive",
    "sdp_msg_pool",
    "sdp_nonce_record",
    "system_config",
    "tpbta",
    "ucp_pool",
    "validated_consensus_state",
]


CATEGORY_RULES = {
    "chain_info": [
        "blockchain",
        "domain_cert",
        "plugin_server_objects",
        "relayer_node",
        "relayer_network",
        "system_config",
        "dt_active_node",
    ],
    "acl": ["cross_chain_msg_acl"],
    "channel_and_lane": ["crosschain_channel", "bta", "tpbta", "embedded_bcdns_tpbta"],
    "message_pool": [
        "sdp_msg_pool",
        "sdp_msg_archive",
        "auth_msg_pool",
        "auth_msg_archive",
        "reliable_crosschain_msg_pool",
        "ucp_pool",
        "sdp_nonce_record",
    ],
    "ptc_and_proof": [
        "ptc_service",
        "ptc_trust_root",
        "ptc_verify_anchor",
        "embedded_bcdns_ptc_cert",
        "embedded_bcdns_ptc_trust_root",
        "embedded_bcdns_ptc_verify_anchor",
        "validated_consensus_state",
        "anchor_process",
    ],
    "scheduler": ["blockchain_dt_task", "biz_dt_task", "mark_dt_task"],
    "bcdns_and_cert": [
        "bcdns_service",
        "domain_cert_application",
        "domain_space_cert",
        "embedded_bcdns_cert_application",
        "embedded_bcdns_domain_cert",
        "embedded_bcdns_domain_router",
        "embedded_bcdns_domain_space_cert",
        "embedded_bcdns_relayer_cert",
    ],
}


SEMANTIC_HINTS = {
    "blockchain": "物理链注册表，通常承载 blockchainId、产品类型、链侧插件上下文与合约部署状态。",
    "domain_cert": "逻辑域名与物理链实例映射，是 domain -> blockchainId 的第一来源。",
    "plugin_server_objects": "插件服务节点注册表，可用于页面展示 plugin-server 地址、服务域名与支持产品。",
    "cross_chain_msg_acl": "跨链 ACL 授权规则，说明哪些 sender/receiver 域名和身份组合被允许。",
    "crosschain_channel": "跨链通道关系表，若为空说明域间路由/通道尚未真正建成。",
    "bta": "BTA 主体信息，通道可验证锚点基础数据，若为空无法展示稳定的链路证明基础。",
    "tpbta": "带 PTC 语义的 TpBTA 数据，常用于 lane 与验证锚点绑定。",
    "ucp_pool": "统一跨链包池，可视为统一消息/统一证明承载层。",
    "auth_msg_pool": "认证消息池，承载 AM 层中间态。",
    "sdp_msg_pool": "SDP 业务消息池，最接近前端要展示的业务消息生命周期。",
    "reliable_crosschain_msg_pool": "可靠重试层消息池，适合展示重试、补偿、失败原因。",
    "ptc_service": "PTC 服务注册表，可展示 PTC 服务类型、状态与配置。",
    "ptc_trust_root": "PTC 信任根。",
    "ptc_verify_anchor": "PTC 验证锚点版本。",
    "validated_consensus_state": "经过验证的共识状态，用于证明链上状态可被 PTC/Relayer 信任。",
    "anchor_process": "链锚定/监听进度，可用于展示 relayer 在各链上的监听高度。",
    "blockchain_dt_task": "区块链级调度任务，用于展示 relayer 当前有哪些链上任务在跑。",
    "biz_dt_task": "业务级调度任务。",
    "mark_dt_task": "任务标记/完成态记录。",
}


FRONTEND_FIELD_CANDIDATES = {
    "systemStatus.relayerActiveNodes": [
        {"table": "dt_active_node", "field": "node_id"},
        {"table": "dt_active_node", "field": "state"},
    ],
    "systemStatus.pluginServer": [
        {"table": "plugin_server_objects", "field": "ps_id"},
        {"table": "plugin_server_objects", "field": "address"},
        {"table": "plugin_server_objects", "field": "state"},
    ],
    "systemStatus.chainAnchorStatus": [
        {"table": "blockchain", "field": "blockchain_id"},
        {"table": "anchor_process", "field": "block_height"},
        {"table": "anchor_process", "field": "task"},
    ],
    "overview.connectedPhysicalChains": [
        {"table": "blockchain", "field": "blockchain_id"},
    ],
    "overview.connectedDomains": [
        {"table": "domain_cert", "field": "domain"},
        {"table": "domain_cert", "field": "instance"},
    ],
    "overview.messageTotal": [
        {"table": "sdp_msg_pool", "field": "message_id"},
        {"table": "sdp_msg_archive", "field": "message_id"},
        {"table": "ucp_pool", "field": "ucp_id"},
    ],
    "overview.liveFeed": [
        {"table": "sdp_msg_pool", "field": "message_id"},
        {"table": "sdp_msg_pool", "field": "sender_domain_name"},
        {"table": "sdp_msg_pool", "field": "receiver_domain_name"},
        {"table": "sdp_msg_pool", "field": "process_state"},
        {"table": "sdp_msg_pool", "field": "tx_hash"},
        {"table": "ucp_pool", "field": "ucp_id"},
        {"table": "auth_msg_pool", "field": "ucp_id"},
    ],
    "trace.sourceTxHash": [
        {"table": "ucp_pool", "field": "txhash"},
        {"table": "sdp_msg_pool", "field": "tx_hash"},
    ],
    "trace.sourceBlockHeight": [
        {"table": "anchor_process", "field": "block_height"},
    ],
    "trace.proofPayload": [
        {"table": "ucp_pool", "field": "tp_proof"},
        {"table": "validated_consensus_state", "field": "raw_vcs"},
    ],
    "trace.ptcResult": [
        {"table": "ptc_service", "field": "service_id"},
        {"table": "ptc_verify_anchor", "field": "version_num"},
    ],
    "trace.targetExecution": [
        {"table": "sdp_msg_pool", "field": "tx_success"},
        {"table": "sdp_msg_pool", "field": "tx_fail_reason"},
        {"table": "reliable_crosschain_msg_pool", "field": "status"},
        {"table": "reliable_crosschain_msg_pool", "field": "error_msg"},
    ],
    "analytics.chainHeatmap": [
        {"table": "sdp_msg_pool", "field": "sender_blockchain_product"},
        {"table": "sdp_msg_pool", "field": "receiver_blockchain_product"},
        {"table": "domain_cert", "field": "instance"},
    ],
    "analytics.domainHeatmap": [
        {"table": "sdp_msg_pool", "field": "sender_domain_name"},
        {"table": "sdp_msg_pool", "field": "receiver_domain_name"},
        {"table": "cross_chain_msg_acl", "field": "owner_domain"},
        {"table": "cross_chain_msg_acl", "field": "grant_domain"},
    ],
    "analytics.appHeatmap": [
        {"table": "sdp_msg_pool", "field": "sender_identity"},
        {"table": "sdp_msg_pool", "field": "receiver_identity"},
        {"table": "cross_chain_msg_acl", "field": "owner_identity"},
        {"table": "cross_chain_msg_acl", "field": "grant_identity"},
    ],
}


@dataclass
class DbConfig:
    host: str
    port: int
    database: str
    user: str
    password: str
    output_dir: Path


class MysqlCliConnection:
    def __init__(self, cfg: DbConfig):
        self.cfg = cfg

    def query(self, sql: str):
        cmd = [
            "mysql",
            f"-h{self.cfg.host}",
            f"-P{self.cfg.port}",
            f"-u{self.cfg.user}",
            f"-p{self.cfg.password}",
            "-D",
            self.cfg.database,
            "--batch",
            "--raw",
            "-e",
            sql,
        ]
        try:
            completed = subprocess.run(
                cmd,
                check=True,
                capture_output=True,
                text=True,
            )
        except FileNotFoundError as exc:
            raise RuntimeError(
                "Neither `pymysql` nor `mysql` CLI is available. "
                "Install `pymysql` or ensure `mysql` is in PATH."
            ) from exc
        except subprocess.CalledProcessError as exc:
            raise RuntimeError(exc.stderr.strip() or exc.stdout.strip()) from exc

        rows = list(csv.reader(completed.stdout.splitlines(), delimiter="\t"))
        if not rows:
            return []
        header = rows[0]
        data = []
        for raw_row in rows[1:]:
            row = {}
            for idx, col in enumerate(header):
                row[col] = raw_row[idx] if idx < len(raw_row) else ""
            data.append(row)
        return data


def load_config() -> DbConfig:
    return DbConfig(
        host=os.getenv("RELAYER_DB_HOST", "127.0.0.1"),
        port=int(os.getenv("RELAYER_DB_PORT", "3306")),
        database=os.getenv("RELAYER_DB_NAME", "relayer"),
        user=os.getenv("RELAYER_DB_USER", "root"),
        password=os.getenv("RELAYER_DB_PASSWORD", ""),
        output_dir=Path(os.getenv("RELAYER_OUTPUT_DIR", "out")),
    )


def connect(cfg: DbConfig):
    if HAVE_PYMYSQL:
        try:
            return pymysql.connect(
                host=cfg.host,
                port=cfg.port,
                user=cfg.user,
                password=cfg.password,
                database=cfg.database,
                charset="utf8mb4",
                cursorclass=DictCursor,
            )
        except Exception:
            pass
    return MysqlCliConnection(cfg)


def fetch_all(cur, sql: str, args=None):
    if hasattr(cur, "execute"):
        cur.execute(sql, args or ())
        return list(cur.fetchall())
    if args:
        formatted = sql
        for arg in args:
            value = str(arg).replace("'", "\\'")
            formatted = formatted.replace("%s", f"'{value}'", 1)
        return cur.query(formatted)
    return cur.query(sql)


def categorize_table(table_name: str) -> List[str]:
    categories = []
    for category, tables in CATEGORY_RULES.items():
        if table_name in tables:
            categories.append(category)
    if not categories:
        categories.append("uncategorized")
    return categories


def infer_missing_capabilities(row_counts: Dict[str, int]) -> List[Dict[str, object]]:
    gaps = []
    if row_counts.get("crosschain_channel", 0) == 0:
        gaps.append(
            {
                "layer": "通道层",
                "severity": "high",
                "reason": "crosschain_channel 为空，无法证明 testdomain1/testdomain2 已形成可运行的 relayer 通道。",
            }
        )
    if row_counts.get("bta", 0) == 0 or row_counts.get("tpbta", 0) == 0:
        gaps.append(
            {
                "layer": "证明锚点层",
                "severity": "high",
                "reason": "BTA/TpBTA 为空，前端无法稳定展示 lane、锚点版本、PTC 绑定关系。",
            }
        )
    if row_counts.get("ucp_pool", 0) == 0:
        gaps.append(
            {
                "layer": "统一消息层",
                "severity": "high",
                "reason": "ucp_pool 为空，无法从真实库中还原 unified cross-chain package / unified proof 生命周期。",
            }
        )
    if row_counts.get("sdp_msg_pool", 0) == 0 and row_counts.get("sdp_msg_archive", 0) == 0:
        gaps.append(
            {
                "layer": "业务消息层",
                "severity": "high",
                "reason": "sdp_msg_pool/sdp_msg_archive 为空，无法直接做 live feed、trace、heatmap。",
            }
        )
    if row_counts.get("auth_msg_pool", 0) == 0 and row_counts.get("auth_msg_archive", 0) == 0:
        gaps.append(
            {
                "layer": "认证消息层",
                "severity": "medium",
                "reason": "auth_msg 池为空，AM 处理细节与中间态无法回放。",
            }
        )
    if row_counts.get("validated_consensus_state", 0) == 0:
        gaps.append(
            {
                "layer": "PTC 验证结果层",
                "severity": "medium",
                "reason": "validated_consensus_state 为空，说明当前未沉淀已验证共识状态，proof 展示需要额外缓存表。",
            }
        )
    return gaps


def build_report(
    cfg: DbConfig,
    tables: List[Dict[str, object]],
    columns_by_table: Dict[str, List[Dict[str, object]]],
    indexes_by_table: Dict[str, List[Dict[str, object]]],
    row_counts: Dict[str, int],
    missing_capabilities: List[Dict[str, object]],
) -> str:
    lines = []
    lines.append("# Relayer Schema Exploration Report")
    lines.append("")
    lines.append("## Connection")
    lines.append("")
    lines.append(f"- host: `{cfg.host}`")
    lines.append(f"- port: `{cfg.port}`")
    lines.append(f"- database: `{cfg.database}`")
    lines.append(f"- user: `{cfg.user}`")
    lines.append("")
    lines.append("## Highlighted Tables")
    lines.append("")
    for table in tables:
        table_name = table["table_name"]
        lines.append(f"### {table_name}")
        lines.append(f"- rowCount: `{row_counts.get(table_name, 0)}`")
        lines.append(f"- categories: `{', '.join(categorize_table(table_name))}`")
        lines.append(f"- semanticHint: {SEMANTIC_HINTS.get(table_name, '待人工补充语义。')}")
        lines.append("- columns:")
        for column in columns_by_table.get(table_name, []):
            key_flag = column["column_key"] or "-"
            lines.append(
                f"  - `{column['column_name']}` `{column['column_type']}` key=`{key_flag}` null=`{column['is_nullable']}`"
            )
        lines.append("- indexes:")
        for index in indexes_by_table.get(table_name, []):
            lines.append(
                f"  - `{index['index_name']}` seq={index['seq_in_index']} column=`{index['column_name']}` unique=`{not bool(index['non_unique'])}`"
            )
        lines.append("")
    lines.append("## Missing Capabilities")
    lines.append("")
    for gap in missing_capabilities:
        lines.append(
            f"- [{gap['severity'].upper()}] {gap['layer']}: {gap['reason']}"
        )
    lines.append("")
    return "\n".join(lines)


def main():
    cfg = load_config()
    cfg.output_dir.mkdir(parents=True, exist_ok=True)

    conn = connect(cfg)
    try:
        if hasattr(conn, "cursor"):
            with conn:
                with conn.cursor() as cur:
                    tables = fetch_all(
                        cur,
                        """
                        SELECT TABLE_NAME AS table_name, TABLE_ROWS AS table_rows
                        FROM information_schema.TABLES
                        WHERE TABLE_SCHEMA = %s
                        ORDER BY TABLE_NAME
                        """,
                        (cfg.database,),
                    )
                    columns = fetch_all(
                        cur,
                        """
                        SELECT
                            TABLE_NAME AS table_name,
                            COLUMN_NAME AS column_name,
                            COLUMN_TYPE AS column_type,
                            IS_NULLABLE AS is_nullable,
                            COLUMN_KEY AS column_key,
                            EXTRA AS extra,
                            COLUMN_COMMENT AS column_comment,
                            ORDINAL_POSITION AS ordinal_position
                        FROM information_schema.COLUMNS
                        WHERE TABLE_SCHEMA = %s
                        ORDER BY TABLE_NAME, ORDINAL_POSITION
                        """,
                        (cfg.database,),
                    )
                    indexes = fetch_all(
                        cur,
                        """
                        SELECT
                            TABLE_NAME AS table_name,
                            INDEX_NAME AS index_name,
                            NON_UNIQUE AS non_unique,
                            SEQ_IN_INDEX AS seq_in_index,
                            COLUMN_NAME AS column_name
                        FROM information_schema.STATISTICS
                        WHERE TABLE_SCHEMA = %s
                        ORDER BY TABLE_NAME, INDEX_NAME, SEQ_IN_INDEX
                        """,
                        (cfg.database,),
                    )
        else:
            tables = fetch_all(
                conn,
                """
                SELECT TABLE_NAME AS table_name, TABLE_ROWS AS table_rows
                FROM information_schema.TABLES
                WHERE TABLE_SCHEMA = %s
                ORDER BY TABLE_NAME
                """,
                (cfg.database,),
            )
            columns = fetch_all(
                conn,
                """
                SELECT
                    TABLE_NAME AS table_name,
                    COLUMN_NAME AS column_name,
                    COLUMN_TYPE AS column_type,
                    IS_NULLABLE AS is_nullable,
                    COLUMN_KEY AS column_key,
                    EXTRA AS extra,
                    COLUMN_COMMENT AS column_comment,
                    ORDINAL_POSITION AS ordinal_position
                FROM information_schema.COLUMNS
                WHERE TABLE_SCHEMA = %s
                ORDER BY TABLE_NAME, ORDINAL_POSITION
                """,
                (cfg.database,),
            )
            indexes = fetch_all(
                conn,
                """
                SELECT
                    TABLE_NAME AS table_name,
                    INDEX_NAME AS index_name,
                    NON_UNIQUE AS non_unique,
                    SEQ_IN_INDEX AS seq_in_index,
                    COLUMN_NAME AS column_name
                FROM information_schema.STATISTICS
                WHERE TABLE_SCHEMA = %s
                ORDER BY TABLE_NAME, INDEX_NAME, SEQ_IN_INDEX
                """,
                (cfg.database,),
            )
    except Exception as exc:
        print(
            "Failed to connect to MySQL.\n"
            f"host={cfg.host} port={cfg.port} db={cfg.database} user={cfg.user}\n"
            "Please check RELAYER_DB_* environment variables, especially RELAYER_DB_PASSWORD.\n"
            f"Original error: {exc}",
            file=sys.stderr,
        )
        sys.exit(1)

    real_tables_set = set(REAL_TABLES)
    tables = [t for t in tables if t["table_name"] in real_tables_set]
    row_counts = {t["table_name"]: int(t["table_rows"] or 0) for t in tables}

    columns_by_table: Dict[str, List[Dict[str, object]]] = defaultdict(list)
    for column in columns:
        if column["table_name"] in real_tables_set:
            columns_by_table[column["table_name"]].append(column)

    indexes_by_table: Dict[str, List[Dict[str, object]]] = defaultdict(list)
    for index in indexes:
        if index["table_name"] in real_tables_set:
            indexes_by_table[index["table_name"]].append(index)

    data_dictionary = {
        "connection": {
            "host": cfg.host,
            "port": cfg.port,
            "database": cfg.database,
            "user": cfg.user,
        },
        "tables": [],
    }
    for table in tables:
        table_name = table["table_name"]
        data_dictionary["tables"].append(
            {
                "tableName": table_name,
                "isHighlighted": True,
                "rowCount": row_counts.get(table_name, 0),
                "categories": categorize_table(table_name),
                "semanticHint": SEMANTIC_HINTS.get(table_name, "待人工补充语义。"),
                "columns": columns_by_table.get(table_name, []),
                "indexes": indexes_by_table.get(table_name, []),
            }
        )

    missing_capabilities = infer_missing_capabilities(row_counts)
    frontend_mapping = {
        "generatedFrom": "relayer schema explorer",
        "fieldMappings": FRONTEND_FIELD_CANDIDATES,
        "missingCapabilities": missing_capabilities,
    }

    report = build_report(
        cfg=cfg,
        tables=tables,
        columns_by_table=columns_by_table,
        indexes_by_table=indexes_by_table,
        row_counts=row_counts,
        missing_capabilities=missing_capabilities,
    )

    (cfg.output_dir / "schema_dictionary.json").write_text(
        json.dumps(data_dictionary, ensure_ascii=False, indent=2),
        encoding="utf-8",
    )
    (cfg.output_dir / "frontend_field_mapping.json").write_text(
        json.dumps(frontend_mapping, ensure_ascii=False, indent=2),
        encoding="utf-8",
    )
    (cfg.output_dir / "schema_report.md").write_text(report, encoding="utf-8")

    print(f"Generated: {cfg.output_dir / 'schema_dictionary.json'}")
    print(f"Generated: {cfg.output_dir / 'frontend_field_mapping.json'}")
    print(f"Generated: {cfg.output_dir / 'schema_report.md'}")


if __name__ == "__main__":
    main()
