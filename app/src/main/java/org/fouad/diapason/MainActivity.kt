package org.fouad.diapason

import android.app.Activity
import android.graphics.Color
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Bundle
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Diapason + Métronome, version 0.1.
 *
 * Une seule activité, un seul fichier Kotlin, aucune bibliothèque externe.
 * L'interface est construite en code (pas de fichier XML d'écran) pour que
 * les élèves voient tout au même endroit.
 *
 * Les deux fonctions marchent EN MÊME TEMPS : chacune a son propre fil
 * d'exécution (thread) et sa propre sortie audio (AudioTrack), Android
 * mélange les deux sons tout seul.
 */
class MainActivity : Activity() {

    // ---- Réglages généraux -------------------------------------------------
    private val frequenceEchantillonnage = 44100   // qualité CD, en hertz

    // ---- Diapason ----------------------------------------------------------
    @Volatile private var diapasonEnMarche = false
    private var filDiapason: Thread? = null
    private lateinit var boutonDiapason: Button

    // ---- Métronome ---------------------------------------------------------
    @Volatile private var metronomeEnMarche = false
    @Volatile private var tempoBpm = 96             // battements par minute
    private var filMetronome: Thread? = null
    private lateinit var boutonMetronome: Button
    private lateinit var texteTempo: TextView
    private lateinit var curseurTempo: SeekBar
    private lateinit var voyant: TextView           // le rond qui clignote

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        construireEcran()
    }

    override fun onDestroy() {
        // On arrête proprement les deux fils quand on quitte l'application.
        arreterDiapason()
        arreterMetronome()
        super.onDestroy()
    }

    // =======================================================================
    //  L'écran
    // =======================================================================

    private fun construireEcran() {
        val racine = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 48, 48, 48)
        }

        racine.addView(titre("Diapason + Métronome", 30f))

        // --- Partie diapason ---
        racine.addView(titre("Diapason — La 440 Hz", 22f))
        boutonDiapason = grosBouton("▶  Jouer le La") {
            if (diapasonEnMarche) arreterDiapason() else demarrerDiapason()
        }
        racine.addView(boutonDiapason)

        // --- Partie métronome ---
        racine.addView(titre("Métronome", 22f))

        texteTempo = titre("$tempoBpm bpm", 40f)
        racine.addView(texteTempo)

        // Le voyant : un gros rond qui s'allume à chaque temps,
        // en rouge sur le premier temps de la mesure.
        voyant = TextView(this).apply {
            text = "●"
            textSize = 64f
            gravity = Gravity.CENTER
            setTextColor(Color.LTGRAY)
        }
        racine.addView(voyant)

        // Boutons − et + côte à côte.
        val lignePlusMoins = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
        }
        lignePlusMoins.addView(grosBouton("−") { changerTempo(tempoBpm - 1) },
            LinearLayout.LayoutParams(0, -2, 1f))
        lignePlusMoins.addView(grosBouton("+") { changerTempo(tempoBpm + 1) },
            LinearLayout.LayoutParams(0, -2, 1f))
        racine.addView(lignePlusMoins)

        // Curseur de 40 à 208 bpm : le SeekBar compte de 0 à 168, on ajoute 40.
        curseurTempo = SeekBar(this).apply {
            max = 208 - 40
            progress = tempoBpm - 40
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(bar: SeekBar?, valeur: Int, deUtilisateur: Boolean) {
                    if (deUtilisateur) changerTempo(valeur + 40)
                }
                override fun onStartTrackingTouch(bar: SeekBar?) {}
                override fun onStopTrackingTouch(bar: SeekBar?) {}
            })
        }
        racine.addView(curseurTempo)

        boutonMetronome = grosBouton("▶  Démarrer le métronome") {
            if (metronomeEnMarche) arreterMetronome() else demarrerMetronome()
        }
        racine.addView(boutonMetronome)

        racine.addView(TextView(this).apply {
            text = "Les deux peuvent fonctionner en même temps.\n" +
                    "Mesure de 4 temps, accent sur le premier."
            textSize = 16f
            gravity = Gravity.CENTER
            setPadding(0, 32, 0, 0)
        })

        setContentView(racine)
    }

    private fun titre(texte: String, taille: Float): TextView =
        TextView(this).apply {
            text = texte
            textSize = taille
            gravity = Gravity.CENTER
            setPadding(0, 24, 0, 12)
        }

    private fun grosBouton(texte: String, action: () -> Unit): Button =
        Button(this).apply {
            text = texte
            textSize = 22f
            setPadding(24, 36, 24, 36)
            setOnClickListener { action() }
        }

    private fun changerTempo(nouveau: Int) {
        tempoBpm = nouveau.coerceIn(40, 208)
        texteTempo.text = "$tempoBpm bpm"
        curseurTempo.progress = tempoBpm - 40
    }

    // =======================================================================
    //  Le diapason : une sinusoïde de 440 Hz en continu
    // =======================================================================

    private fun demarrerDiapason() {
        diapasonEnMarche = true
        boutonDiapason.text = "■  Arrêter le La"

        filDiapason = Thread {
            val piste = creerPisteAudio()
            piste.play()

            // On envoie le son par petits blocs de 1024 échantillons.
            // La phase avance en continu pour ne jamais faire de « clic ».
            var phase = 0.0
            val pasPhase = 2.0 * PI * 440.0 / frequenceEchantillonnage
            var gain = 0.0                       // fondu d'entrée et de sortie
            val bloc = ShortArray(1024)

            while (diapasonEnMarche || gain > 0.001) {
                val gainCible = if (diapasonEnMarche) 0.6 else 0.0
                for (i in bloc.indices) {
                    // Le gain glisse doucement vers sa cible : pas de clic.
                    gain += (gainCible - gain) * 0.0005
                    bloc[i] = (sin(phase) * gain * Short.MAX_VALUE).toInt().toShort()
                    phase += pasPhase
                    if (phase > 2.0 * PI) phase -= 2.0 * PI
                }
                piste.write(bloc, 0, bloc.size)
            }

            piste.stop()
            piste.release()
        }.apply { start() }
    }

    private fun arreterDiapason() {
        diapasonEnMarche = false
        if (::boutonDiapason.isInitialized) boutonDiapason.text = "▶  Jouer le La"
        // Le fil se termine tout seul après le fondu de sortie.
    }

    // =======================================================================
    //  Le métronome : un clic précis à chaque temps
    // =======================================================================

    private fun demarrerMetronome() {
        metronomeEnMarche = true
        boutonMetronome.text = "■  Arrêter le métronome"

        // Deux clics préfabriqués, chargés d'avance dans des pistes audio
        // prêtes à jouer : aigu et fort pour le premier temps, plus grave
        // et doux pour les autres. Les préparer avant permet de les lancer
        // exactement à l'heure, sans délai de fabrication.
        val pisteAccent = creerPisteClic(fabriquerClic(frequence = 2000.0, volume = 0.9))
        val pisteNormale = creerPisteClic(fabriquerClic(frequence = 1200.0, volume = 0.6))
        var accentDejaJoue = false
        var normalDejaJoue = false

        filMetronome = Thread {
            var temps = 0                        // 0, 1, 2, 3 puis on recommence
            var prochainTemps = System.nanoTime() // heure prévue du prochain clic

            while (metronomeEnMarche) {
                // Attendre jusqu'à l'heure prévue, au plus juste :
                // on dort presque tout le délai, puis on guette la fin.
                attendreJusqua(prochainTemps)
                if (!metronomeEnMarche) break

                val accent = (temps % 4 == 0)
                if (accent) {
                    jouerClic(pisteAccent, accentDejaJoue); accentDejaJoue = true
                } else {
                    jouerClic(pisteNormale, normalDejaJoue); normalDejaJoue = true
                }

                // Le voyant s'allume, puis s'éteint après 120 ms.
                runOnUiThread {
                    voyant.setTextColor(if (accent) Color.RED else Color.DKGRAY)
                }
                voyant.postDelayed({ voyant.setTextColor(Color.LTGRAY) }, 120)

                temps++
                // L'intervalle dépend du tempo ACTUEL : on peut donc
                // changer le tempo pendant que le métronome joue.
                val intervalleNs = 60_000_000_000L / tempoBpm
                prochainTemps += intervalleNs
                // Si on a pris du retard (téléphone occupé), on repart de
                // maintenant plutôt que d'enchaîner des clics en rafale.
                val maintenant = System.nanoTime()
                if (prochainTemps < maintenant) prochainTemps = maintenant + intervalleNs
            }

            // Fin du fil : on libère les pistes audio.
            pisteAccent.release()
            pisteNormale.release()
        }.apply { start() }
    }

    private fun arreterMetronome() {
        metronomeEnMarche = false
        if (::boutonMetronome.isInitialized) {
            boutonMetronome.text = "▶  Démarrer le métronome"
        }
        if (::voyant.isInitialized) voyant.setTextColor(Color.LTGRAY)
    }

    /** Dort jusqu'à l'instant prévu (en nanosecondes), le plus précisément possible. */
    private fun attendreJusqua(instantNs: Long) {
        while (metronomeEnMarche) {
            val resteNs = instantNs - System.nanoTime()
            if (resteNs <= 0) return
            if (resteNs > 3_000_000) {
                // Il reste plus de 3 ms : on dort, en gardant 2 ms de marge.
                Thread.sleep((resteNs - 2_000_000) / 1_000_000)
            }
            // Sinon, on boucle sans dormir pour viser juste.
        }
    }

    /** Fabrique un petit clic de 50 ms qui s'éteint progressivement. */
    private fun fabriquerClic(frequence: Double, volume: Double): ShortArray {
        val duree = frequenceEchantillonnage / 20        // 50 ms
        return ShortArray(duree) { i ->
            val enveloppe = exp(-i * 5.0 / duree)        // décroissance douce
            val onde = sin(2.0 * PI * frequence * i / frequenceEchantillonnage)
            (onde * enveloppe * volume * Short.MAX_VALUE).toInt().toShort()
        }
    }

    /** Charge un clic dans une piste « statique », prête à être rejouée. */
    private fun creerPisteClic(clic: ShortArray): AudioTrack {
        val piste = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setSampleRate(frequenceEchantillonnage)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .build()
            )
            .setBufferSizeInBytes(clic.size * 2)   // 2 octets par échantillon
            .setTransferMode(AudioTrack.MODE_STATIC)
            .build()
        piste.write(clic, 0, clic.size)
        return piste
    }

    /** Rejoue un clic déjà chargé, depuis le début. */
    private fun jouerClic(piste: AudioTrack, dejaJoue: Boolean) {
        if (dejaJoue) {
            piste.stop()
            piste.reloadStaticData()   // rembobine au début du clic
        }
        piste.play()
    }

    // =======================================================================
    //  Audio : création d'une piste de sortie
    // =======================================================================

    private fun creerPisteAudio(): AudioTrack {
        val tailleTampon = AudioTrack.getMinBufferSize(
            frequenceEchantillonnage,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        )
        return AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setSampleRate(frequenceEchantillonnage)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .build()
            )
            .setBufferSizeInBytes(maxOf(tailleTampon, 8192))
            .setTransferMode(AudioTrack.MODE_STREAM)
            .build()
    }
}
