package com.spellsayer;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.Executor;
import javax.annotation.Nullable;
import javax.sound.sampled.UnsupportedAudioFileException;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import lombok.extern.slf4j.Slf4j;
import net.runelite.client.ui.ColorScheme;
import net.runelite.client.ui.DynamicGridLayout;
import net.runelite.client.ui.FontManager;
import net.runelite.client.ui.PluginPanel;
import net.runelite.client.ui.components.IconTextField;
import net.runelite.client.util.Filepath;

/**
 * Lists the spells which have a sound, or those matching a search, with a sound picker for each.
 */
@Slf4j
class SpellSayerPanel extends PluginPanel
{
	private static final int MAX_RESULTS = 25;
	private static final String NO_SOUND = "No sound";
	private static final String ADD_FILE = "Choose a file...";

	private final SpellSayerPlugin plugin;
	private final SoundLibrary library;
	private final Executor executor;

	private final IconTextField search = new IconTextField();
	private final JPanel rows = new JPanel(new DynamicGridLayout(0, 1, 0, 5));

	private Collection<String> spells = List.of();
	private List<String> sounds = List.of();

	SpellSayerPanel(SpellSayerPlugin plugin, SoundLibrary library, Executor executor)
	{
		this.plugin = plugin;
		this.library = library;
		this.executor = executor;

		JLabel title = new JLabel("Spell Sayer");
		title.setFont(FontManager.getRunescapeBoldFont());
		add(title);

		search.setIcon(IconTextField.Icon.SEARCH);
		search.setPreferredSize(new Dimension(0, 30));
		search.setBackground(ColorScheme.DARKER_GRAY_COLOR);
		search.setHoverBackgroundColor(ColorScheme.DARK_GRAY_HOVER_COLOR);
		search.setToolTipText("Search for a spell");
		search.getDocument().addDocumentListener(new DocumentListener()
		{
			@Override
			public void insertUpdate(DocumentEvent e)
			{
				rebuild();
			}

			@Override
			public void removeUpdate(DocumentEvent e)
			{
				rebuild();
			}

			@Override
			public void changedUpdate(DocumentEvent e)
			{
				rebuild();
			}
		});
		add(search);

		rows.setBackground(ColorScheme.DARK_GRAY_COLOR);
		add(rows);
		rebuild();
	}

	void setSpells(Collection<String> spells)
	{
		this.spells = spells;
		rebuild();
	}

	/**
	 * Picks up files which were added to the folder by hand.
	 */
	@Override
	public void onActivate()
	{
		executor.execute(() ->
		{
			try
			{
				List<String> found = library.list();
				SwingUtilities.invokeLater(() ->
				{
					sounds = found;
					rebuild();
				});
			}
			catch (Exception e)
			{
				log.warn("Unable to list sounds", e);
			}
		});
	}

	void rebuild()
	{
		String query = search.getText().trim().toLowerCase(Locale.ROOT);
		List<String> shown = new ArrayList<>();
		for (String spell : spells)
		{
			if (query.isEmpty() ? plugin.getSound(spell) != null : spell.toLowerCase(Locale.ROOT).contains(query))
			{
				shown.add(spell);
			}
		}

		rows.removeAll();
		if (spells.isEmpty())
		{
			rows.add(message("Loading spells..."));
		}
		else if (query.isEmpty())
		{
			rows.add(message(shown.isEmpty()
				? "Search for a spell above,<br>then choose a sound for it."
				: "Spells with a sound.<br>Search above to add more."));
		}
		else if (shown.isEmpty())
		{
			rows.add(message("No spells found."));
		}

		shown.stream().limit(MAX_RESULTS).forEach(spell -> rows.add(createRow(spell)));
		if (shown.size() > MAX_RESULTS)
		{
			rows.add(message((shown.size() - MAX_RESULTS) + " more.<br>Type more of the name to narrow the list."));
		}

		rows.revalidate();
		rows.repaint();
	}

	private static JLabel message(String text)
	{
		JLabel label = new JLabel("<html>" + text + "</html>");
		label.setFont(FontManager.getRunescapeSmallFont());
		label.setForeground(ColorScheme.LIGHT_GRAY_COLOR);
		return label;
	}

	private JPanel createRow(String spell)
	{
		String current = plugin.getSound(spell);

		JPanel row = new JPanel(new BorderLayout(5, 5));
		row.setBackground(ColorScheme.DARKER_GRAY_COLOR);
		row.setBorder(new EmptyBorder(6, 6, 6, 6));
		row.add(new JLabel(spell), BorderLayout.NORTH);

		JComboBox<String> picker = new JComboBox<>();
		// Stops long file names from widening the panel
		picker.setPrototypeDisplayValue(ADD_FILE);
		picker.addItem(NO_SOUND);
		sounds.forEach(picker::addItem);
		if (current != null && !sounds.contains(current))
		{
			picker.addItem(current);
		}
		picker.addItem(ADD_FILE);
		picker.setSelectedItem(current == null ? NO_SOUND : current);
		picker.setToolTipText(current);
		row.add(picker, BorderLayout.CENTER);

		JButton play = new JButton("Play");
		play.setToolTipText("Play this sound");
		play.setEnabled(current != null);
		play.addActionListener(e -> plugin.play(current));
		row.add(play, BorderLayout.EAST);

		picker.addActionListener(e ->
		{
			Object selected = picker.getSelectedItem();
			// Rebuilding replaces the picker, so let it finish handling this event first
			SwingUtilities.invokeLater(() ->
			{
				if (ADD_FILE.equals(selected))
				{
					chooseFile(spell);
				}
				else
				{
					setSound(spell, NO_SOUND.equals(selected) ? null : (String) selected);
				}
			});
		});
		return row;
	}

	private void setSound(String spell, @Nullable String sound)
	{
		plugin.setSound(spell, sound);
		rebuild();
	}

	private void chooseFile(String spell)
	{
		List<Filepath> files = new Filepath.Chooser()
			.setIsOpen()
			.setAcceptsFiles()
			.setDialogTitle("Choose a sound for " + spell)
			.addExtensionFilter("WAV audio (*.wav)", "wav")
			.showDialog(this);
		if (files == null || files.isEmpty())
		{
			rebuild();
			return;
		}

		executor.execute(() ->
		{
			try
			{
				String sound = library.add(files.get(0));
				List<String> found = library.list();
				SwingUtilities.invokeLater(() ->
				{
					sounds = found;
					setSound(spell, sound);
				});
			}
			catch (UnsupportedAudioFileException e)
			{
				log.debug("Rejected sound", e);
				showError("That file can't be played. Use a 16-bit PCM .wav file.");
			}
			catch (Exception e)
			{
				log.warn("Unable to add sound", e);
				showError("That file couldn't be added: " + e.getMessage());
			}
		});
	}

	private void showError(String message)
	{
		SwingUtilities.invokeLater(() ->
		{
			rebuild();
			JOptionPane.showMessageDialog(this, message, "Spell Sayer", JOptionPane.ERROR_MESSAGE);
		});
	}
}
