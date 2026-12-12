import QtQuick

Window {
    id: splash

    property bool ready: false
    property int maxWait: 12000
    property bool introDone: false

    property real clock: 0
    property real charge: 0
    property real assemble: 0
    property real heroScale: 1
    property real heroSpin: 0
    property real shake: 0
    property real shockA: 0
    property real shockB: 0
    property real sparkT: 0
    property real energy: 0
    property real eqRadius: 0
    property real beatOn: 0
    property real dotIn: 0
    property real dotFall: -460
    property real squash: 0
    property real mintFlash: 0
    property real cometOn: 0
    property real type: 0
    property real wave: 0
    property real drop: 0
    property real burst: 0
    property bool finishing: false

    readonly property real beat: 0.5
    readonly property real beatPhase: (clock % beat) / beat
    readonly property real pulse: Math.exp(-beatPhase * 5) * beatOn

    readonly property color accent: "#6C63FF"
    readonly property color accentLight: "#B4AEFF"
    readonly property color mint: "#2FD772"
    readonly property color spark: "#D9F7E4"

    readonly property real cx: width / 2
    readonly property real cy: 236
    readonly property real reach: Math.min(cx, cy, height - cy) - 10
    readonly property real logoScale: 170 / 481
    readonly property real wordScale: 180 / 528

    readonly property var letterX: [3, 78, 189, 274, 348, 455]
    readonly property var letterY: [4, 3, 4, 4, 4, 4]

    signal finished()

    function tryFinish() {
        if (ready && introDone)
            finish()
    }

    onReadyChanged: tryFinish()
    onIntroDoneChanged: tryFinish()

    function finish() {
        if (finishing)
            return
        finishing = true
        intro.stop()
        outro.start()
    }

    function clamp01(v) {
        return Math.max(0, Math.min(1, v))
    }

    function backOut(p) {
        const c1 = 1.70158
        const c3 = c1 + 1
        return 1 + c3 * Math.pow(p - 1, 3) + c1 * Math.pow(p - 1, 2)
    }

    transientParent: null
    flags: Qt.SplashScreen | Qt.FramelessWindowHint | Qt.WindowStaysOnTopHint
    color: "transparent"
    width: 520
    height: 520
    x: Screen.virtualX + (Screen.width - width) / 2
    y: Screen.virtualY + (Screen.height - height) / 2
    visible: true

    component Part: Item {
        id: part

        property string name
        property int pad: 32
        property real glow: 1

        width: body.implicitWidth
        height: body.implicitHeight

        Image {
            x: -part.pad
            y: -part.pad
            source: "../images/splash/" + part.name + (part.pad === 14 ? "-halo.png" : "-glow.png")
            smooth: true
            opacity: part.glow
        }

        Image {
            id: body

            source: "../images/splash/" + part.name + ".png"
            smooth: true
            mipmap: true
        }
    }

    FrameAnimation {
        running: splash.visible
        onTriggered: splash.clock += frameTime
    }

    Timer {
        interval: splash.maxWait
        running: true
        onTriggered: splash.finish()
    }

    Item {
        id: stage

        width: parent.width
        height: parent.height
        x: Math.sin(splash.clock * 95) * splash.shake * 7
        y: Math.cos(splash.clock * 83) * splash.shake * 5
        opacity: 0

        Repeater {
            model: [
                { "t": "shockA", "c": "#8C86FF" },
                { "t": "shockB", "c": "#2FD772" }
            ]

            delegate: Rectangle {
                required property var modelData
                readonly property real t: splash[modelData.t]
                readonly property real size: Math.min(60 + t * 380, splash.reach * 2)

                width: size
                height: size
                radius: size / 2
                x: splash.cx - size / 2
                y: splash.cy - size / 2
                color: "transparent"
                border.color: modelData.c
                border.width: 1 + 4 * (1 - t)
                opacity: t > 0 && t < 1 ? 0.85 * (1 - t) : 0
            }
        }

        Item {
            id: beatRings

            anchors.fill: parent
            opacity: splash.beatOn

            Repeater {
                model: 2

                Rectangle {
                    required property int index
                    readonly property real t: index === 0 ? splash.beatPhase : (splash.beatPhase + 0.5) % 1
                    readonly property real size: Math.min((splash.eqRadius * 2 + 20) * (1 + t * 0.55), splash.reach * 2)

                    width: size
                    height: size
                    radius: size / 2
                    x: splash.cx - size / 2
                    y: splash.cy - size / 2
                    color: "transparent"
                    border.color: splash.accent
                    border.width: 2
                    opacity: (index === 0 ? 0.5 : 0.22) * (1 - t)
                }
            }
        }

        Item {
            id: equalizer

            anchors.fill: parent
            visible: splash.eqRadius > 1

            Repeater {
                model: 56

                Item {
                    id: bar

                    required property int index
                    readonly property real level: Math.abs(Math.sin(splash.clock * 2.1 + index * 0.55) * Math.cos(splash.clock * 1.3 + index * 0.23))
                    readonly property real raw: 3 + splash.energy * (5 + 22 * level + 15 * splash.pulse * (0.5 + 0.5 * Math.sin(index * 1.7)))
                    readonly property real room: Math.max(1, splash.reach - splash.eqRadius - 6)
                    readonly property real h: room * (1 - Math.exp(-raw / room))

                    x: splash.cx
                    y: splash.cy
                    rotation: index * 360 / 56

                    Rectangle {
                        x: -4.5
                        y: -splash.eqRadius - bar.h - 3
                        width: 9
                        height: bar.h + 6
                        radius: 4.5
                        color: bar.index % 7 === 0 ? splash.mint : splash.accent
                        opacity: 0.22
                    }

                    Rectangle {
                        x: -1.75
                        y: -splash.eqRadius - bar.h
                        width: 3.5
                        height: bar.h
                        radius: 1.75
                        gradient: Gradient {
                            GradientStop { position: 0.0; color: bar.index % 7 === 0 ? splash.mint : splash.accentLight }
                            GradientStop { position: 1.0; color: splash.accent }
                        }
                    }

                    Rectangle {
                        x: -1.75
                        y: -splash.eqRadius - bar.h
                        width: 3.5
                        height: bar.h
                        radius: 1.75
                        color: splash.mint
                        opacity: splash.mintFlash
                    }
                }
            }
        }

        Repeater {
            model: 2

            Repeater {
                id: comet

                required property int index

                model: 8

                Rectangle {
                    required property int index
                    readonly property real a: splash.clock * 2.4 + comet.index * Math.PI - index * 0.085
                    readonly property real r: splash.eqRadius + 28
                    readonly property real size: 7 - index * 0.7

                    width: size
                    height: size
                    radius: size / 2
                    x: splash.cx + Math.cos(a) * r - size / 2
                    y: splash.cy + Math.sin(a) * r - size / 2
                    color: comet.index === 0 ? splash.mint : splash.accentLight
                    opacity: splash.cometOn * (1 - index / 8)
                }
            }
        }

        Repeater {
            model: 18

            Rectangle {
                required property int index
                readonly property real a: index * Math.PI * 2 / 18 + Math.sin(index * 3.1) * 0.25
                readonly property real r: Math.min(60 + splash.sparkT * (110 + (index % 3) * 40), splash.reach - 20)

                width: 7
                height: 7
                rotation: 45
                color: index % 3 === 0 ? splash.mint : (index % 3 === 1 ? splash.spark : splash.accentLight)
                x: splash.cx + Math.cos(a) * r - width / 2
                y: splash.cy + Math.sin(a) * r + splash.sparkT * splash.sparkT * 40 - height / 2
                opacity: splash.sparkT > 0 && splash.sparkT < 1 ? 1 - splash.sparkT : 0
                scale: 1.3 - splash.sparkT
            }
        }

        Image {
            width: 134 * splash.logoScale * 2.2
            height: 135 * splash.logoScale * 2.2
            x: splash.cx - width / 2
            y: splash.cy - height / 2
            source: "../images/splash/logo-dot-glow.png"
            smooth: true
            scale: splash.charge * (0.85 + 0.15 * Math.sin(splash.clock * 30))
            opacity: splash.charge
        }

        Item {
            id: logo

            readonly property real sep: 12 * splash.pulse
            readonly property real ghostFade: splash.clamp01((1 - splash.assemble) * 3)

            width: 366
            height: 481
            x: splash.cx - width / 2
            y: splash.cy - height / 2
            scale: splash.logoScale * splash.heroScale * (1 + 0.03 * splash.pulse)
            rotation: splash.heroSpin

            Repeater {
                model: 3

                Item {
                    id: ghost

                    required property int index
                    readonly property real lag: (index + 1) * 0.07
                    readonly property real a: Math.max(0, splash.assemble - lag) / (1 - lag)

                    anchors.fill: parent
                    opacity: splash.assemble > lag ? 0.3 * (1 - index * 0.3) * logo.ghostFade : 0

                    Image {
                        x: 3 - (1 - ghost.a) * 380
                        y: 3 - (1 - ghost.a) * 290
                        rotation: -(1 - ghost.a) * 140
                        source: "../images/splash/logo-left-glow.png"
                    }

                    Image {
                        x: 122 + (1 - ghost.a) * 380
                        y: 70 + (1 - ghost.a) * 290
                        rotation: -(1 - ghost.a) * 140
                        source: "../images/splash/logo-right-glow.png"
                    }
                }
            }

            Part {
                name: "logo-left"
                x: 3 - (1 - splash.assemble) * 380 - logo.sep
                y: 3 - (1 - splash.assemble) * 290 - logo.sep
                rotation: -(1 - splash.assemble) * 140
                opacity: splash.clamp01(splash.assemble * 4)
                glow: 0.55 + 0.45 * splash.pulse
            }

            Part {
                name: "logo-right"
                x: 122 + (1 - splash.assemble) * 380 + logo.sep
                y: 70 + (1 - splash.assemble) * 290 + logo.sep
                rotation: -(1 - splash.assemble) * 140
                opacity: splash.clamp01(splash.assemble * 4)
                glow: 0.55 + 0.45 * splash.pulse
            }

            Part {
                name: "logo-dot"
                x: 148
                y: 205 + splash.dotFall
                opacity: splash.dotIn
                glow: Math.min(1, 0.45 + 0.55 * splash.pulse + splash.mintFlash)
                transformOrigin: Item.Bottom
                transform: Scale {
                    origin.x: 35
                    origin.y: 71
                    xScale: 1 + splash.squash * 0.45 + 0.12 * splash.pulse
                    yScale: 1 - splash.squash * 0.4 + 0.12 * splash.pulse
                }
            }
        }

        Item {
            id: wordmark

            width: 528
            height: 110
            x: splash.cx - 90
            y: splash.cy + 118
            scale: splash.wordScale
            transformOrigin: Item.TopLeft

            Repeater {
                model: 6

                Part {
                    id: letter

                    required property int index
                    readonly property real p: splash.clamp01((splash.type - index) / 1.6)
                    readonly property real e: splash.backOut(p)
                    readonly property real w: splash.clamp01(splash.wave * 2 - index * 0.2)
                    readonly property real d: splash.clamp01(splash.drop * 2 - index * 0.15)

                    name: "letter-" + index
                    pad: 14
                    glow: 0.9
                    x: splash.letterX[index]
                    y: splash.letterY[index] + (1 - e) * 70 - Math.sin(w * Math.PI) * 26 + d * d * 120
                    rotation: (1 - e) * -25 + d * 30 * (index % 2 === 0 ? -1 : 1)
                    scale: 0.3 + 0.7 * e
                    opacity: splash.clamp01(p * 3) * (1 - d)
                }
            }
        }
    }

    Item {
        id: flash

        anchors.fill: parent
        opacity: 0

        Repeater {
            model: 7

            Rectangle {
                required property int index
                readonly property real size: (40 + index * 26) * (0.3 + splash.burst * 2)

                width: size
                height: size
                radius: size / 2
                x: splash.cx - size / 2
                y: splash.cy - size / 2
                color: index < 2 ? "#FFFFFF" : (index < 4 ? splash.mint : splash.accent)
                opacity: index < 2 ? 0.5 : 0.12
            }
        }
    }

    SequentialAnimation {
        id: intro

        running: true

        ParallelAnimation {
            NumberAnimation { target: stage; property: "opacity"; to: 1; duration: 120 }
            NumberAnimation { target: splash; property: "charge"; to: 1; duration: 600; easing.type: Easing.OutCubic }
            SequentialAnimation {
                PauseAnimation { duration: 200 }
                NumberAnimation { target: splash; property: "assemble"; to: 1; duration: 460; easing.type: Easing.InQuad }
            }
        }

        PropertyAction { target: splash; property: "heroScale"; value: 1.18 }

        ParallelAnimation {
            NumberAnimation { target: splash; property: "heroScale"; to: 1; duration: 700; easing.type: Easing.OutElastic; easing.amplitude: 1.0; easing.period: 0.35 }
            NumberAnimation { target: splash; property: "charge"; to: 0; duration: 150 }
            NumberAnimation { target: splash; property: "shake"; from: 1; to: 0; duration: 450; easing.type: Easing.OutQuad }
            NumberAnimation { target: splash; property: "shockA"; from: 0; to: 1; duration: 650; easing.type: Easing.OutCubic }
            NumberAnimation { target: splash; property: "sparkT"; from: 0; to: 1; duration: 850; easing.type: Easing.OutCubic }
            NumberAnimation { target: splash; property: "eqRadius"; to: 124; duration: 750; easing.type: Easing.OutBack; easing.overshoot: 2.2 }
            NumberAnimation { target: splash; property: "beatOn"; to: 1; duration: 400 }
            SequentialAnimation {
                NumberAnimation { target: splash; property: "energy"; to: 1.8; duration: 150; easing.type: Easing.OutQuad }
                NumberAnimation { target: splash; property: "energy"; to: 1; duration: 600; easing.type: Easing.OutCubic }
            }
            SequentialAnimation {
                PauseAnimation { duration: 380 }
                NumberAnimation { target: splash; property: "dotIn"; to: 1; duration: 80 }
                NumberAnimation { target: splash; property: "dotFall"; to: 0; duration: 320; easing.type: Easing.InQuad }
            }
        }

        ParallelAnimation {
            SequentialAnimation {
                NumberAnimation { target: splash; property: "squash"; to: 1; duration: 70; easing.type: Easing.OutQuad }
                NumberAnimation { target: splash; property: "squash"; to: 0; duration: 550; easing.type: Easing.OutElastic; easing.amplitude: 1.0; easing.period: 0.3 }
            }
            NumberAnimation { target: splash; property: "shockB"; from: 0; to: 1; duration: 650; easing.type: Easing.OutCubic }
            NumberAnimation { target: splash; property: "mintFlash"; from: 1; to: 0; duration: 750; easing.type: Easing.OutQuad }
            NumberAnimation { target: splash; property: "shake"; from: 0.5; to: 0; duration: 300; easing.type: Easing.OutQuad }
            SequentialAnimation {
                NumberAnimation { target: splash; property: "energy"; to: 1.6; duration: 120 }
                NumberAnimation { target: splash; property: "energy"; to: 1; duration: 500; easing.type: Easing.OutCubic }
            }
            NumberAnimation { target: splash; property: "cometOn"; to: 1; duration: 600 }
            SequentialAnimation {
                PauseAnimation { duration: 250 }
                NumberAnimation { target: splash; property: "type"; to: 6.6; duration: 800 }
            }
        }

        PauseAnimation { duration: 350 }

        NumberAnimation { target: splash; property: "wave"; to: 1; duration: 900 }

        ScriptAction { script: splash.introDone = true }
    }

    SequentialAnimation {
        id: outro

        ParallelAnimation {
            NumberAnimation { target: splash; property: "drop"; to: 1; duration: 450; easing.type: Easing.InQuad }
            NumberAnimation { target: splash; property: "cometOn"; to: 0; duration: 300 }
            NumberAnimation { target: splash; property: "energy"; to: 2.2; duration: 220; easing.type: Easing.OutQuad }
            SequentialAnimation {
                PauseAnimation { duration: 180 }
                ParallelAnimation {
                    NumberAnimation { target: splash; property: "eqRadius"; to: 0; duration: 500; easing.type: Easing.InBack; easing.overshoot: 2.0 }
                    NumberAnimation { target: splash; property: "heroScale"; to: 0; duration: 500; easing.type: Easing.InBack; easing.overshoot: 2.0 }
                    NumberAnimation { target: splash; property: "heroSpin"; to: 220; duration: 500; easing.type: Easing.InQuad }
                }
            }
        }
        ParallelAnimation {
            NumberAnimation { target: stage; property: "opacity"; to: 0; duration: 140 }
            NumberAnimation { target: splash; property: "burst"; to: 1; duration: 340; easing.type: Easing.OutCubic }
            SequentialAnimation {
                NumberAnimation { target: flash; property: "opacity"; to: 1; duration: 70 }
                NumberAnimation { target: flash; property: "opacity"; to: 0; duration: 270; easing.type: Easing.InQuad }
            }
        }
        ScriptAction { script: splash.finished() }
    }

    MouseArea {
        anchors.fill: parent
        onClicked: splash.finish()
    }
}
