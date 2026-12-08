"""audit hardening: token_version, refresh_tokens, pvp submission flags, friendship status, sync_events constraint

Revision ID: 0007_audit_hardening
Revises: 0006_activity_feed_reactions
Create Date: 2026-12-04 04:05:00.000000
"""
from __future__ import annotations

from typing import Sequence, Union

from alembic import op
import sqlalchemy as sa

revision: str = "0007_audit_hardening"
down_revision: Union[str, None] = "0006_activity_feed_reactions"
branch_labels: Union[str, Sequence[str], None] = None
depends_on: Union[str, Sequence[str], None] = None


def upgrade() -> None:
    with op.batch_alter_table("users", schema=None) as batch_op:
        batch_op.add_column(sa.Column("token_version", sa.Integer(), nullable=False, server_default="0"))
        batch_op.add_column(sa.Column("pvp_rating", sa.Integer(), nullable=False, server_default="1000"))
        batch_op.add_column(sa.Column("last_active_day", sa.String(length=16), nullable=False, server_default=""))

    op.create_table(
        "refresh_tokens",
        sa.Column("jti", sa.String(length=64), nullable=False),
        sa.Column("user_id", sa.String(length=36), nullable=False),
        sa.Column("family_id", sa.String(length=64), nullable=False),
        sa.Column("revoked", sa.Boolean(), nullable=False),
        sa.Column("created_at_ms", sa.BigInteger(), nullable=False),
        sa.Column("expires_at_ms", sa.BigInteger(), nullable=False),
        sa.ForeignKeyConstraint(["user_id"], ["users.id"], ondelete="CASCADE"),
        sa.PrimaryKeyConstraint("jti"),
    )
    with op.batch_alter_table("refresh_tokens", schema=None) as batch_op:
        batch_op.create_index(batch_op.f("ix_refresh_tokens_family_id"), ["family_id"], unique=False)
        batch_op.create_index(batch_op.f("ix_refresh_tokens_user_id"), ["user_id"], unique=False)

    with op.batch_alter_table("pvp_matches", schema=None) as batch_op:
        batch_op.add_column(sa.Column("player1_submitted", sa.Boolean(), nullable=False, server_default=sa.false()))
        batch_op.add_column(sa.Column("player2_submitted", sa.Boolean(), nullable=False, server_default=sa.false()))

    with op.batch_alter_table("friendships", schema=None) as batch_op:
        batch_op.add_column(sa.Column("status", sa.String(length=16), nullable=False, server_default="ACCEPTED"))

    with op.batch_alter_table("sync_events", schema=None) as batch_op:
        batch_op.create_unique_constraint("uq_sync_events_user_event", ["user_id", "event_id"])


def downgrade() -> None:
    with op.batch_alter_table("sync_events", schema=None) as batch_op:
        batch_op.drop_constraint("uq_sync_events_user_event", type_="unique")

    with op.batch_alter_table("friendships", schema=None) as batch_op:
        batch_op.drop_column("status")

    with op.batch_alter_table("pvp_matches", schema=None) as batch_op:
        batch_op.drop_column("player2_submitted")
        batch_op.drop_column("player1_submitted")

    with op.batch_alter_table("refresh_tokens", schema=None) as batch_op:
        batch_op.drop_index(batch_op.f("ix_refresh_tokens_user_id"))
        batch_op.drop_index(batch_op.f("ix_refresh_tokens_family_id"))
    op.drop_table("refresh_tokens")

    with op.batch_alter_table("users", schema=None) as batch_op:
        batch_op.drop_column("last_active_day")
        batch_op.drop_column("pvp_rating")
        batch_op.drop_column("token_version")
