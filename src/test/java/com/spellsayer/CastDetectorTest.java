package com.spellsayer;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import org.junit.Before;
import org.junit.Test;

public class CastDetectorTest
{
	private final CastDetector detector = new CastDetector();

	@Before
	public void login()
	{
		assertNull(detector.onMagicXp(1000, 1, "Fire Surge"));
	}

	@Test
	public void clickThenXpIsOneCast()
	{
		detector.onSpellClicked("Vengeance", 5);
		assertEquals("Vengeance", detector.onMagicXp(1112, 6, null));
		assertNull(detector.onMagicXp(1200, 7, null));
	}

	@Test
	public void clickWithoutXpGainIsNotACast()
	{
		detector.onSpellClicked("Vengeance", 5);
		assertNull(detector.onMagicXp(1000, 6, null));
	}

	@Test
	public void clickExpires()
	{
		detector.onSpellClicked("Vengeance", 5);
		assertNull(detector.onMagicXp(1112, 6 + CastDetector.CLICK_TIMEOUT_TICKS, null));
	}

	@Test
	public void clickTakesPriorityOverAutocast()
	{
		detector.onSpellClicked("Vengeance", 5);
		assertEquals("Vengeance", detector.onMagicXp(1112, 6, "Fire Surge"));
		assertEquals("Fire Surge", detector.onMagicXp(1200, 10, "Fire Surge"));
	}

	@Test
	public void onlyOneCastPerTick()
	{
		assertEquals("Ice Barrage", detector.onMagicXp(1052, 5, "Ice Barrage"));
		assertNull(detector.onMagicXp(1100, 5, "Ice Barrage"));
	}

	@Test
	public void homeTeleportIsCastOnceWhenAnimationStarts()
	{
		detector.onSpellClicked("Lumbridge Home Teleport", 5);
		assertNull(detector.onMagicXp(1112, 5, null));
		assertEquals("Lumbridge Home Teleport", detector.onAnimationStarted(6));
		assertNull(detector.onAnimationStarted(7));
	}

	@Test
	public void homeTeleportClickExpires()
	{
		detector.onSpellClicked("Lumbridge Home Teleport", 5);
		assertNull(detector.onAnimationStarted(6 + CastDetector.HOME_TELEPORT_TIMEOUT_TICKS));
	}

	@Test
	public void animationsAreNotCastsOfOtherSpells()
	{
		detector.onSpellClicked("Vengeance", 5);
		assertNull(detector.onAnimationStarted(6));
		assertEquals("Vengeance", detector.onMagicXp(1112, 6, null));
	}

	@Test
	public void clickingAnotherSpellReplacesHomeTeleport()
	{
		detector.onSpellClicked("Lumbridge Home Teleport", 5);
		detector.onSpellClicked("Vengeance", 6);
		assertNull(detector.onAnimationStarted(6));
	}

	@Test
	public void resetForgetsXpAndClick()
	{
		detector.onSpellClicked("Vengeance", 5);
		detector.reset();
		assertNull(detector.onMagicXp(5000, 6, null));
		assertNull(detector.onMagicXp(5100, 7, null));
	}
}
