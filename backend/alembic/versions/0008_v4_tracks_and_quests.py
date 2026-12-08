"""v4 tracks and quests: users.active_track_id, user_track_node_progress, user_daily_quests

Revision ID: 0008_v4_tracks_and_quests
Revises: 0007_audit_hardening
Create Date: 2026-12-08 12:00:00.000000
"""
from __future__ import annotations

from typing import Sequence, Union

from alembic import op
import sqlalchemy as sa

revision: str = "0008_v4_tracks_and_quests"
down_revision: Union[str, None] = "0007_audit_hardening"
branch_labels: Union[str, Sequence[str], None] = None
depends_on: Union[str, Sequence[str], None] = None


def upgrade() -> None:
    with op.batch_alter_table("users", schema=None) as batch_op:
        batch_op.add_column(
            sa.Column("active_track_id", sa.String(length=32), nullable=True, server_default="BACKEND")
        )

    op.create_table(
        "user_track_node_progress",
        sa.Column("id", sa.Integer(), autoincrement=True, nullable=False),
        sa.Column("user_id", sa.String(length=64), nullable=False),
        sa.Column("track_id", sa.String(length=32), nullable=False),
        sa.Column("node_id", sa.String(length=64), nullable=False),
        sa.Column("best_accuracy", sa.Integer(), nullable=False),
        sa.Column("completed_at", sa.BigInteger(), nullable=False),
        sa.Column("last_completed_at", sa.BigInteger(), nullable=False),
        sa.ForeignKeyConstraint(["user_id"], ["users.id"], ondelete="CASCADE"),
        sa.PrimaryKeyConstraint("id"),
        sa.UniqueConstraint("user_id", "track_id", "node_id", name="uq_track_node_progress_user_track_node"),
    )
    with op.batch_alter_table("user_track_node_progress", schema=None) as batch_op:
        batch_op.create_index(batch_op.f("ix_user_track_node_progress_user_id"), ["user_id"], unique=False)

    op.create_table(
        "user_daily_quests",
        sa.Column("id", sa.Integer(), autoincrement=True, nullable=False),
        sa.Column("user_id", sa.String(length=64), nullable=False),
        sa.Column("quest_date", sa.String(length=10), nullable=False),
        sa.Column("quest_type", sa.String(length=32), nullable=False),
        sa.Column("progress", sa.Integer(), nullable=False),
        sa.Column("target", sa.Integer(), nullable=False),
        sa.Column("claimed", sa.Boolean(), nullable=False),
        sa.ForeignKeyConstraint(["user_id"], ["users.id"], ondelete="CASCADE"),
        sa.PrimaryKeyConstraint("id"),
        sa.UniqueConstraint("user_id", "quest_date", "quest_type", name="uq_daily_quests_user_date_type"),
    )
    with op.batch_alter_table("user_daily_quests", schema=None) as batch_op:
        batch_op.create_index(batch_op.f("ix_user_daily_quests_user_id"), ["user_id"], unique=False)


def downgrade() -> None:
    with op.batch_alter_table("user_daily_quests", schema=None) as batch_op:
        batch_op.drop_index(batch_op.f("ix_user_daily_quests_user_id"))
    op.drop_table("user_daily_quests")

    with op.batch_alter_table("user_track_node_progress", schema=None) as batch_op:
        batch_op.drop_index(batch_op.f("ix_user_track_node_progress_user_id"))
    op.drop_table("user_track_node_progress")

    with op.batch_alter_table("users", schema=None) as batch_op:
        batch_op.drop_column("active_track_id")
