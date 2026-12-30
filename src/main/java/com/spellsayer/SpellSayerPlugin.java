package com.spellsayer;

import com.google.inject.Provides;
import java.util.Locale;
import java.util.concurrent.ScheduledExecutorService;
import javax.annotation.Nullable;
import javax.inject.Inject;
import javax.swing.SwingUtilities;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.Player;
import net.runelite.api.Skill;
import net.runelite.api.events.AnimationChanged;
import net.runelite.api.events.FakeXpDrop;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.MenuOptionClicked;
import net.runelite.api.events.StatChanged;
import net.runelite.api.widgets.Widget;
import net.runelite.client.audio.AudioPlayer;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.events.ProfileChanged;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.ui.ClientToolbar;
import net.runelite.client.ui.NavigationButton;
import net.runelite.client.util.ImageUtil;

@Slf4j
@PluginDescriptor(
	name = "Spell Sayer",
	description = "Plays your own audio files when you cast the spells you choose",
	tags = {"thrall", "spell", "magic", "cast", "sound", "audio"},
	internalName = "spell-sayer"
)
public class SpellSayerPlugin extends Plugin
{
	@Inject
	private Client client;

	@Inject
	private ClientThread clientThread;

	@Inject
	private ClientToolbar clientToolbar;

	@Inject
	private ConfigManager configManager;

	@Inject
	private SpellSayerConfig config;

	@Inject
	private AudioPlayer audioPlayer;

	@Inject
	private ScheduledExecutorService executor;

	@Inject
	private SpellRepository spells;

	private final CastDetector castDetector = new CastDetector();
	private SoundLibrary library;
	private SpellSayerPanel panel;
	private NavigationButton navButton;

	@Override
	protected void startUp()
	{
		library = new SoundLibrary(this::getPluginDirectory);
		panel = new SpellSayerPanel(this, library, executor);
		navButton = NavigationButton.builder()
			.tooltip("Spell Sayer")
			.icon(ImageUtil.loadImageResource(SpellSayerPlugin.class, "icon.png"))
			.priority(10)
			.panel(panel)
			.build();
		clientToolbar.addNavigation(navButton);

		SpellSayerPanel startedPanel = panel;
		clientThread.invokeLater(() ->
		{
			// The game cache isn't available until the login screen
			if (client.getGameState().getState() < GameState.LOGIN_SCREEN.getState())
			{
				return false;
			}

			castDetector.reset();
			if (client.getGameState() == GameState.LOGGED_IN)
			{
				castDetector.onMagicXp(client.getSkillExperience(Skill.MAGIC), client.getTickCount(), null);
			}

			spells.load();
			var names = spells.getNames();
			log.debug("Loaded {} spells", names.size());
			SwingUtilities.invokeLater(() -> startedPanel.setSpells(names));
			return true;
		});
	}

	@Override
	protected void shutDown()
	{
		clientToolbar.removeNavigation(navButton);
		navButton = null;
		panel = null;
	}

	@Subscribe
	public void onProfileChanged(ProfileChanged event)
	{
		SpellSayerPanel currentPanel = panel;
		SwingUtilities.invokeLater(currentPanel::rebuild);
	}

	@Subscribe
	public void onGameStateChanged(GameStateChanged event)
	{
		switch (event.getGameState())
		{
			case LOGIN_SCREEN:
			case LOGGING_IN:
			case HOPPING:
				castDetector.reset();
		}
	}

	@Subscribe
	public void onMenuOptionClicked(MenuOptionClicked event)
	{
		int componentId;
		switch (event.getMenuAction())
		{
			case CC_OP:
			case CC_OP_LOW_PRIORITY:
				componentId = event.getParam1();
				break;
			case WIDGET_TARGET_ON_GAME_OBJECT:
			case WIDGET_TARGET_ON_NPC:
			case WIDGET_TARGET_ON_PLAYER:
			case WIDGET_TARGET_ON_GROUND_ITEM:
			case WIDGET_TARGET_ON_WIDGET:
				Widget selected = client.getSelectedWidget();
				if (selected == null)
				{
					return;
				}
				componentId = selected.getId();
				break;
			default:
				return;
		}

		String spell = spells.getByComponent(componentId);
		if (spell != null)
		{
			castDetector.onSpellClicked(spell, client.getTickCount());
		}
	}

	@Subscribe
	public void onAnimationChanged(AnimationChanged event)
	{
		Player player = client.getLocalPlayer();
		if (player != null && event.getActor() == player && player.getAnimation() != -1)
		{
			onCast(castDetector.onAnimationStarted(client.getTickCount()));
		}
	}

	@Subscribe
	public void onStatChanged(StatChanged event)
	{
		if (event.getSkill() == Skill.MAGIC)
		{
			onCast(castDetector.onMagicXp(event.getXp(), client.getTickCount(), spells.getAutocast()));
		}
	}

	/**
	 * Sent instead of a stat change once the skill has 200m xp.
	 */
	@Subscribe
	public void onFakeXpDrop(FakeXpDrop event)
	{
		if (event.getSkill() == Skill.MAGIC)
		{
			onCast(castDetector.onMagicXpGained(client.getTickCount(), spells.getAutocast()));
		}
	}

	private void onCast(@Nullable String spell)
	{
		if (spell == null)
		{
			return;
		}

		String sound = getSound(spell);
		log.debug("Cast {}, sound: {}", spell, sound);
		if (sound != null)
		{
			play(sound);
		}
	}

	void play(String sound)
	{
		int volume = config.volume();
		if (volume <= 0)
		{
			return;
		}

		float gain = (float) (20 * Math.log10(volume / 100.0));
		SoundLibrary sounds = library;
		executor.execute(() ->
		{
			try
			{
				audioPlayer.play(sounds.get(sound), gain);
			}
			catch (Exception e)
			{
				log.warn("Unable to play sound '{}'", sound, e);
			}
		});
	}

	@Nullable
	String getSound(String spell)
	{
		return configManager.getConfiguration(SpellSayerConfig.GROUP, configKey(spell));
	}

	void setSound(String spell, @Nullable String sound)
	{
		if (sound == null)
		{
			configManager.unsetConfiguration(SpellSayerConfig.GROUP, configKey(spell));
		}
		else
		{
			configManager.setConfiguration(SpellSayerConfig.GROUP, configKey(spell), sound);
		}
	}

	@Override
	public void resetConfiguration()
	{
		for (String key : configManager.getConfigurationKeys(SpellSayerConfig.GROUP + ".spell_"))
		{
			configManager.unsetConfiguration(SpellSayerConfig.GROUP, key.substring(SpellSayerConfig.GROUP.length() + 1));
		}

		SpellSayerPanel currentPanel = panel;
		if (currentPanel != null)
		{
			SwingUtilities.invokeLater(currentPanel::rebuild);
		}
	}

	static String configKey(String spell)
	{
		return "spell_" + spell.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "_");
	}

	@Provides
	SpellSayerConfig provideConfig(ConfigManager configManager)
	{
		return configManager.getConfig(SpellSayerConfig.class);
	}
}
