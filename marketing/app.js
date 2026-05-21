/* ==========================================================================
   PIANOFORTE INTERACTIVE WEB ENGINE
   Web Audio API Synth & Device Carousel Logic
   ========================================================================== */

document.addEventListener('DOMContentLoaded', () => {
    // -------------------------------------------------------------
    // 1. Phone Emulator Carousel Mappings
    // -------------------------------------------------------------
    const btnDashboard = document.getElementById('btn-show-dashboard');
    const btnLesson = document.getElementById('btn-show-lesson');
    const screenDashboard = document.getElementById('screen-dashboard');
    const screenLesson = document.getElementById('screen-lesson');

    let carouselInterval;

    function showScreen(screen) {
        if (screen === 'dashboard') {
            btnDashboard.classList.add('active');
            btnLesson.classList.remove('active');
            screenDashboard.classList.add('active');
            screenLesson.classList.remove('active');
        } else {
            btnDashboard.classList.remove('active');
            btnLesson.classList.add('active');
            screenDashboard.classList.remove('active');
            screenLesson.classList.add('active');
        }
    }

    // Manual Event Handlers
    btnDashboard.addEventListener('click', () => {
        showScreen('dashboard');
        resetCarouselTimer();
    });

    btnLesson.addEventListener('click', () => {
        showScreen('lesson');
        resetCarouselTimer();
    });

    // Automatic Interval Cycle (8 seconds)
    function startCarouselTimer() {
        carouselInterval = setInterval(() => {
            if (screenDashboard.classList.contains('active')) {
                showScreen('lesson');
            } else {
                showScreen('dashboard');
            }
        }, 8000);
    }

    function resetCarouselTimer() {
        clearInterval(carouselInterval);
        startCarouselTimer();
    }

    startCarouselTimer();

    // -------------------------------------------------------------
    // 2. High-Fidelity Web Audio Synthesizer
    // -------------------------------------------------------------
    let audioCtx = null;
    const activeSources = {}; // Track active oscillators by note to prevent double-play

    // Initialize AudioContext lazily on user gesture to obey autoplay limits
    function initAudioContext() {
        if (!audioCtx) {
            audioCtx = new (window.AudioContext || window.webkitAudioContext)();
        }
        if (audioCtx.state === 'suspended') {
            audioCtx.resume();
        }
    }

    // MIDI Note frequency calculations
    function midiToFreq(midi) {
        return 440 * Math.pow(2, (midi - 69) / 12);
    }

    // Synthesizes a realistic warm piano wave
    function playNoteSound(midi, noteName) {
        initAudioContext();
        if (!audioCtx) return;

        // Prevent double triggers if already playing
        if (activeSources[noteName]) {
            stopNoteSound(noteName);
        }

        const frequency = midiToFreq(midi);
        const startTime = audioCtx.currentTime;

        // Base Gain Node for ADSR envelope
        const gainNode = audioCtx.createGain();
        gainNode.gain.setValueAtTime(0, startTime);
        // Soft instantaneous attack to prevent clicking
        gainNode.gain.linearRampToValueAtTime(0.3, startTime + 0.008); 
        // Realistic exponential volume decay
        gainNode.gain.exponentialRampToValueAtTime(0.001, startTime + 2.5);

        // Subtly mix fundamental tone + odd & even harmonics to model piano string resonance
        const oscillators = [];
        const harmonics = [
            { ratio: 1, gain: 1.0 },   // Fundamental frequency
            { ratio: 2, gain: 0.35 },  // 1st octave
            { ratio: 3, gain: 0.15 },  // Perfect fifth harmonic
            { ratio: 4, gain: 0.08 }   // 2nd octave harmonic
        ];

        harmonics.forEach(harmonic => {
            const osc = audioCtx.createOscillator();
            osc.type = 'sine';
            osc.frequency.setValueAtTime(frequency * harmonic.ratio, startTime);

            const oscGain = audioCtx.createGain();
            oscGain.gain.setValueAtTime(harmonic.gain, startTime);

            osc.connect(oscGain);
            oscGain.connect(gainNode);
            oscillators.push(osc);
        });

        gainNode.connect(audioCtx.destination);

        // Start all oscillators
        oscillators.forEach(osc => osc.start(startTime));

        // Store references to stop them cleanly
        activeSources[noteName] = {
            oscillators: oscillators,
            gainNode: gainNode,
            timer: setTimeout(() => {
                stopNoteSound(noteName);
            }, 2500)
        };
    }

    function stopNoteSound(noteName) {
        const source = activeSources[noteName];
        if (source) {
            clearTimeout(source.timer);
            const stopTime = audioCtx ? audioCtx.currentTime : 0;
            
            // Fast fade-out to prevent popping
            try {
                source.gainNode.gain.cancelScheduledValues(stopTime);
                source.gainNode.gain.setValueAtTime(source.gainNode.gain.value, stopTime);
                source.gainNode.gain.exponentialRampToValueAtTime(0.0001, stopTime + 0.08);
                
                setTimeout(() => {
                    source.oscillators.forEach(osc => {
                        try { osc.stop(); } catch(e) {}
                    });
                }, 100);
            } catch(e) {
                source.oscillators.forEach(osc => {
                    try { osc.stop(); } catch(e) {}
                });
            }
            
            delete activeSources[noteName];
        }
    }

    // -------------------------------------------------------------
    // 3. UI Key Triggers (Mouse & Touch Events)
    // -------------------------------------------------------------
    const pianoKeys = document.querySelectorAll('.wkey, .bkey');

    pianoKeys.forEach(key => {
        const note = key.getAttribute('data-note');
        const midi = parseInt(key.getAttribute('data-midi'), 10);

        // Mouse Down / Touch Start
        const handlePress = (e) => {
            e.preventDefault();
            key.classList.add('pressed');
            playNoteSound(midi, note);
        };

        // Mouse Up / Mouse Leave / Touch End
        const handleRelease = () => {
            key.classList.remove('pressed');
            // Allow sounds to decay naturally instead of hard stopping to mimic piano resonance!
        };

        key.addEventListener('mousedown', handlePress);
        key.addEventListener('mouseup', handleRelease);
        key.addEventListener('mouseleave', handleRelease);

        key.addEventListener('touchstart', handlePress, { passive: false });
        key.addEventListener('touchend', handleRelease, { passive: true });
        key.addEventListener('touchcancel', handleRelease, { passive: true });
    });

    // -------------------------------------------------------------
    // 4. PC Computer Keyboard Bindings
    // -------------------------------------------------------------
    // Map standard row keys (A, S, D, F, G, H, J, K, L, ;) to white piano keys
    const keyMap = {
        // White keys
        'a': 'C4', 's': 'D4', 'd': 'E4', 'f': 'F4', 'g': 'G4', 'h': 'A4', 'j': 'B4',
        'k': 'C5', 'l': 'D5', ';': 'E5', "'": 'F5', 'z': 'G5', 'x': 'A5', 'c': 'B5', 'v': 'C6',
        'A': 'C4', 'S': 'D4', 'D': 'E4', 'F': 'F4', 'G': 'G4', 'H': 'A4', 'J': 'B4',
        'K': 'C5', 'L': 'D5', 'Z': 'G5', 'X': 'A5', 'C': 'B5', 'V': 'C6',
        // Black keys
        'w': 'C#4', 'e': 'D#4', 't': 'F#4', 'y': 'G#4', 'u': 'A#4',
        'o': 'C#5', 'p': 'D#5', '[': 'F#5', ']': 'G#5', '\\': 'A#5',
        'W': 'C#4', 'E': 'D#4', 'T': 'F#4', 'Y': 'G#4', 'U': 'A#4',
        'O': 'C#5', 'P': 'D#5'
    };

    const pressedKeyCodes = {}; // Prevent key repeat trigger loops

    window.addEventListener('keydown', (e) => {
        // Exclude inputs if we expand input focus later
        if (e.target.tagName === 'INPUT' || e.target.tagName === 'TEXTAREA') return;

        const noteName = keyMap[e.key];
        if (noteName && !pressedKeyCodes[e.key]) {
            pressedKeyCodes[e.key] = true;
            const targetKey = document.querySelector(`[data-note="${noteName}"]`);
            if (targetKey) {
                targetKey.classList.add('pressed');
                const midi = parseInt(targetKey.getAttribute('data-midi'), 10);
                playNoteSound(midi, noteName);
            }
        }
    });

    window.addEventListener('keyup', (e) => {
        const noteName = keyMap[e.key];
        if (noteName) {
            pressedKeyCodes[e.key] = false;
            const targetKey = document.querySelector(`[data-note="${noteName}"]`);
            if (targetKey) {
                targetKey.classList.remove('pressed');
            }
        }
    });

    // -------------------------------------------------------------
    // 5. Dynamic Key Labels Overlay Toggling
    // -------------------------------------------------------------
    const webLabelToggle = document.getElementById('web-label-toggle');
    const webPiano = document.getElementById('web-piano');

    function updateKeyboardLabels() {
        if (webLabelToggle.checked) {
            webPiano.classList.add('show-labels');
        } else {
            webPiano.classList.remove('show-labels');
        }
    }

    webLabelToggle.addEventListener('change', updateKeyboardLabels);
    
    // Trigger initial rendering to match default "checked"
    updateKeyboardLabels();
});
