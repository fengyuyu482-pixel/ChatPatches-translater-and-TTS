<div align="center">

# ChatStudy — Traduction de Chat en Temps Réel et Synthèse Vocale (TTS) pour Minecraft

**Basé sur Chat Patches : comprenez les joueurs étrangers instantanément, prévisualisez votre message avant l'envoi et écoutez le chat avec des voix IA**

[简体中文](README.md) | [English](README_EN.md) | [日本語](README_JA.md) | [한국어](README_KO.md) | [Русский](README_RU.md) | [Español](README_ES.md) | **Français** | [Tiếng Việt](README_VI.md)

[![Minecraft](https://img.shields.io/badge/Minecraft-1.21.11%20Fabric-62b47a?style=flat-square)](https://fabricmc.net/)
[![License](https://img.shields.io/badge/License-LGPL--3.0-blue?style=flat-square)](LICENSE)

</div>

## 📑 Sommaire rapide

1. [1. Crédits et Licence](#-1-crédits-et-licence)
2. [2. Boutons et Aperçu Visuel](#-2-boutons-et-aperçu-visuel)
3. [3. Traduction du Chat (API et Modèles Locaux)](#-3-traduction-du-chat-api-et-modèles-locaux)
   - [Guide des Modèles Locaux de Traduction](#local-translation-model-guide-fr)
4. [4. Synthèse Vocale (TTS)](#-4-synthèse-vocale-tts)
   - [Guide des Modèles Locaux de Voix](#local-voice-model-guide-fr)

---

## 1. Crédits et Licence

> Fork de **[Chat Patches](https://github.com/mrbuilder1961/ChatPatches)** sous licence **LGPL-3.0** (voir [LICENSE](LICENSE) et [LICENSES/THIRD-PARTY.md](LICENSES/THIRD-PARTY.md)). Toutes les fonctionnalités d'origine (historique, horodatage, recherche, menu contextuel) sont conservées.

| Projet / Ressource | Usage | Licence |
|---|---|---|
| **[Chat Patches](https://github.com/mrbuilder1961/ChatPatches)** | Mod de base original | LGPL-3.0 |
| **[franc](https://github.com/wooorm/franc)** | Liste des langues et systèmes d'écriture | MIT |
| **[Roughly Enough Items (REI)](https://github.com/shedaniel/RoughlyEnoughItems)** | Icône d'engrenage des paramètres | MIT |

Remerciements particuliers à **mrbuilder1961**, **Titus Wormer**, **shedaniel** et aux équipes **Fabric / YACL / Mod Menu**.

---

## 2. Boutons et Aperçu Visuel

### Comment ouvrir et utiliser les fonctions
- **Engrenage des paramètres ⚙️** : appuyez sur `T` pour ouvrir le chat — le **bouton d'engrenage** se trouve juste en bas à droite du réticule (position réglable dans *Chat et Historique*, ou accessible via **Mod Menu**).
- **Menu contextuel par message** : faites un **clic droit** sur n'importe quel message pour **Traduire**, **Lire à voix haute**, **Arrêter la lecture**, **Répondre (`/msg` ou `@pseudo`)** ou **Copier**.
- **Aperçu avant envoi (`Entrée` deux fois)** : tapez votre phrase et appuyez **une fois sur `Entrée`** pour voir la traduction juste au-dessus du champ de saisie. Appuyez **à nouveau sur `Entrée`** pour envoyer, ou sur **`Échap`** pour modifier (compatible avec `/msg` et `/tell`).

### Aperçus

**Traduction automatique du chat et aperçu avant envoi**

<img src="docs/images/01-overview-preview.png" width="88%" alt="Traduction du chat et aperçu avant envoi" />

| Bouton d'engrenage et statut | Menu au clic droit |
| :---: | :---: |
| <img src="docs/images/02-entry-gear.png" width="100%" alt="Emplacement de l'engrenage" /> | <img src="docs/images/03-context-menu.png" width="100%" alt="Menu contextuel" /> |

| Interface de réglages intégrée | Sélecteur avec recherche sur 85 langues |
| :---: | :---: |
| <img src="docs/images/04-settings-ui.png" width="100%" alt="Interface de paramètres" /> | <img src="docs/images/05-language-picker.png" width="100%" alt="Sélecteur de langue" /> |

---

## 3. Traduction du Chat (API et Modèles Locaux)

Les sources gratuites sont **activées par défaut**, aucune clé API n'est requise. Pour une meilleure compréhension de l'argot ou une utilisation hors ligne, vous pouvez ajouter une API cloud ou un LLM local.

### API en ligne (Gratuites intégrées et recommandées)

| Fournisseur | Coût / Clé | Remarques | Lien |
|---|---|---|---|
| **Google / Microsoft Edge** | **Gratuit, sans clé** | Intégrés, rapides et fiables au quotidien | Activés par défaut |
| **Bilibili Index-Translate** | **Gratuit, sans clé** | Intégré (`index-translate.bilibili.com/v1`), style naturel pour le jeu | [Index-Translate GitHub](https://github.com/bilibili/Index-Translate) |
| **MyMemory** | **Gratuit, sans clé** | Solution de secours intégrée pour les phrases courtes (72 langues) | [MyMemory API](https://mymemory.translated.net/doc/spec.php) |
| **DeepSeek** | Paiement à l'usage (très économique) | Meilleure compréhension du contexte et de l'argot sur 85 langues (`deepseek-chat`) | [DeepSeek Platform](https://platform.deepseek.com/) |
| **SiliconFlow** | Crédits de démarrage | Passerelle compatible OpenAI pour les modèles Qwen / DeepSeek | [SiliconFlow](https://cloud.siliconflow.cn/) |

---

<h3 id="local-translation-model-guide-fr">Guide des Modèles Locaux de Traduction</h3>

| Modèle / Outil | Téléchargement | Mémoire / VRAM | Latence | Notes et précautions |
|---|---|---|---|---|
| **Hunyuan `Hy-MT2-1.8B`** *(Testé)* | [HuggingFace](https://huggingface.co/tencent/Hy-MT2-1.8B-GGUF) | **~1,2 Go VRAM** (~2 Go RAM sur CPU) | **0,2–0,5s** (GPU)<br>1–2s (CPU) | Petit modèle dédié à la traduction (port `8090`), axé principalement EN ↔ ZH |
| **Ollama (`qwen2.5:3b` / `7b`)** *(Testé)* | [Ollama](https://ollama.com/) | `3B`: **~2,5 Go**<br>`7B`: **~5 Go** | **0,4–1s** (GPU)<br>2–5s (CPU) | Lancez `ollama run qwen2.5:3b` et indiquez `http://127.0.0.1:11434/v1`. Très performant en français, japonais, etc. |
| **LM Studio** *(Interface graphique)* | [LM Studio](https://lmstudio.ai/) | **2–3 Go** (modèles 2B–3B) | **~0,5s** (GPU) | Alternative graphique sans ligne de commande (port par défaut `1234`) |

> **⚠️ Conseil** : si vous jouez avec des shaders sur un GPU de 8 Go de VRAM ou moins, privilégiez les modèles 1.8B–3B pour préserver vos FPS.

---

## 4. Synthèse Vocale (TTS)

- **Voix système Windows** : intégrée, aucune installation, ~0,2s de latence, impact matériel quasi nul.
- **TTS cloud compatible OpenAI** : utilisez `/v1/audio/speech` (~0,5–1,5s, aucune charge locale).

<h3 id="local-voice-model-guide-fr">Guide des Modèles Locaux de Voix</h3>

| Moteur | Téléchargement | Consommation | Vitesse | Notes et précautions |
|---|---|---|---|---|
| **Piper TTS** *(Testé, option légère)* | [Piper GitHub](https://github.com/rhasspy/piper) | **CPU uniquement**, **150–300 Mo RAM** | **0,1–0,3s** | TTS neuronal ultraléger (30+ langues dont le français). Nécessite `piper_server.py` (port `8100`) |
| **Kokoro-82M** *(Testé, meilleur anglais)* | [Kokoro-82M](https://huggingface.co/hexgrad/Kokoro-82M) · [FastAPI](https://github.com/remsky/Kokoro-FastAPI) | **0,5–1 Go VRAM** (~500 Mo RAM sur CPU) | **0,2–0,5s** (GPU) | Voix très naturelle pour seulement 82M de paramètres. Alignez le port (`8880` / `8101`) dans les réglages |
| **GPT-SoVITS** *(Testé, clonage vocal)* | [GPT-SoVITS GitHub](https://github.com/RVC-Boss/GPT-SoVITS) | **2–3,5 Go VRAM** + 2–4 Go RAM (GPU 4 Go+ recom.) | **1–3s** (GPU) | Clonez n'importe quelle voix ! Nécessite un fichier `.wav` de référence et un entraînement ou des poids prêts |

---

## 📦 Prérequis (Minecraft 1.21.11 Fabric)

1. **[Fabric Loader](https://fabricmc.net/use/)** ≥ `0.19.0`
2. **[Fabric API](https://modrinth.com/mod/fabric-api)**
3. **[Yet Another Config Lib (YACL)](https://modrinth.com/mod/yacl)** v3
*(Optionnel : [Mod Menu](https://modrinth.com/mod/modmenu))*
