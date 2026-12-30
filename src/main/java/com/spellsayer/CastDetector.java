package com.spellsayer;

import javax.annotation.Nullable;

/**
 * Works out when a spell has actually been cast. Clicking a spell isn't enough, since the
 * player may be out of runes or range, so a click only counts once Magic xp is gained.
 * Home teleports give no xp, so those count once the player starts an animation instead.
 */
class CastDetector
{
	/**
	 * How long after a click xp can arrive, allowing for walking into range.
	 */
	static final int CLICK_TIMEOUT_TICKS = 10;

	/**
	 * How long after clicking a home teleport its animation can start.
	 */
	static final int HOME_TELEPORT_TIMEOUT_TICKS = 3;

	private String clickedSpell;
	private String clickedHomeTeleport;
	private int clickTick;
	private int lastXp = -1;
	private int lastCastTick = -1;

	void reset()
	{
		clickedSpell = null;
		clickedHomeTeleport = null;
		lastXp = -1;
		lastCastTick = -1;
	}

	void onSpellClicked(String spell, int tick)
	{
		boolean homeTeleport = isHomeTeleport(spell);
		clickedSpell = homeTeleport ? null : spell;
		clickedHomeTeleport = homeTeleport ? spell : null;
		clickTick = tick;
	}

	/**
	 * @return the home teleport which was cast, or null if this wasn't a cast
	 */
	@Nullable
	String onAnimationStarted(int tick)
	{
		String spell = clickedHomeTeleport;
		// The teleport is a series of animations, so only count the first
		clickedHomeTeleport = null;
		return spell != null && tick - clickTick <= HOME_TELEPORT_TIMEOUT_TICKS ? spell : null;
	}

	private static boolean isHomeTeleport(String spell)
	{
		return spell.endsWith("Home Teleport");
	}

	/**
	 * @param autocastSpell the spell being autocast, if any
	 * @return the spell which was cast, or null if this wasn't a cast
	 */
	@Nullable
	String onMagicXp(int xp, int tick, @Nullable String autocastSpell)
	{
		// The first update after logging in is the current xp, and boosts also send an update
		boolean gained = lastXp != -1 && xp > lastXp;
		lastXp = xp;
		return gained ? onMagicXpGained(tick, autocastSpell) : null;
	}

	@Nullable
	String onMagicXpGained(int tick, @Nullable String autocastSpell)
	{
		if (tick == lastCastTick)
		{
			return null;
		}

		String spell = clickedSpell != null && tick - clickTick <= CLICK_TIMEOUT_TICKS ? clickedSpell : autocastSpell;
		clickedSpell = null;
		if (spell != null)
		{
			lastCastTick = tick;
		}
		return spell;
	}
}
