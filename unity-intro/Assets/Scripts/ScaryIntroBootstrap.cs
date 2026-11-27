using System.Collections;
using UnityEngine;
using UnityEngine.Events;

public sealed class ScaryIntroBootstrap : MonoBehaviour
{
    private const int Forest = 0;
    private const int House = 1;
    private const int Desk = 2;
    private const int Phoenix = 3;
    private const int Debian = 4;
    private const int Password = 5;
    private const int SearchParrot = 6;
    private const int ParrotBoot = 7;
    private const int SignalSearch = 8;
    private const int KernelPanic = 9;
    private const int DoorSlam = 10;
    private const int MonsterReveal = 11;
    private const int FallIntoScreen = 12;

    private static readonly float[] BeatLengths =
    {
        2.6f, 2.3f, 1.8f, 2.1f, 2.3f, 1.9f, 2.6f,
        2.5f, 2.7f, 1.8f, 1.4f, 3f, 2.6f
    };

    private static readonly string[] Captions =
    {
        "Sügaval metsas paistab üksik maja.",
        "Uks avaneb. Astud sisse.",
        "Laual ootavad vana monitor ja ThinkPad.",
        "Phoenixi diagnostika käivitub.",
        "Debian Linux XFCE laadib...",
        "Ekraan küsib parooli.",
        "Majast leiad rohelise Parrot USB-pulga.",
        "Ühendad pulga. Parrot OS laadib.",
        "Otsid arvutist kummalist kohalikku signaali...",
        "KERNEL PANIC. Süsteem peatub.",
        "Uks paukub su selja taga.",
        "Kollane kuju vaatab sind.",
        "Ekraan tõmbab sind endasse."
    };

    public UnityEvent onIntroComplete = new UnityEvent();

    private Camera introCamera;
    private Light screenLight;
    private Transform doorPivot;
    private Transform monster;
    private Transform monsterHead;
    private TextMesh monitorText;
    private AudioSource audioSource;
    private AudioClip bootBeep;
    private AudioClip doorBang;
    private Material bark;
    private Material pineNeedles;
    private Material wallWood;
    private Material darkWood;
    private Material metal;
    private Material screenGlass;
    private Material screenGreen;
    private Material screenRed;
    private Material monsterSkin;
    private Material monsterCloth;
    private Material black;
    private Material bone;
    private int beat = -1;
    private float beatStartedAt;
    private Vector3 cameraFromPosition;
    private Quaternion cameraFromRotation;
    private Vector3 cameraToPosition;
    private Quaternion cameraToRotation;
    private bool finished;
    private GUIStyle captionStyle;
    private GUIStyle speechStyle;
    private GUIStyle skipStyle;

    private void Awake()
    {
        Screen.orientation = ScreenOrientation.LandscapeLeft;
        Application.targetFrameRate = 24;
        QualitySettings.vSyncCount = 0;
        QualitySettings.antiAliasing = 0;
        QualitySettings.shadows = ShadowQuality.HardOnly;
        QualitySettings.shadowResolution = ShadowResolution.Low;
        QualitySettings.shadowDistance = 18;
        QualitySettings.pixelLightCount = 1;
        RenderSettings.fog = true;
        RenderSettings.fogMode = FogMode.ExponentialSquared;
        RenderSettings.fogColor = new Color(0.035f, 0.055f, 0.05f);
        RenderSettings.fogDensity = 0.026f;
        RenderSettings.ambientLight = new Color(0.12f, 0.14f, 0.12f);

        CreateMaterials();
        CreateLighting();
        CreateForest();
        CreateHouse();
        CreateInterior();
        CreateCamera();
        CreateAudio();
        CreateMonster();
        CreateGuiStyles();
        BeginBeat(Forest);
    }

    private void Update()
    {
        if (finished) return;

        float progress = Mathf.Clamp01((Time.unscaledTime - beatStartedAt) / BeatLengths[beat]);
        if (progress >= 1)
        {
            if (beat == FallIntoScreen)
            {
                CompleteIntro();
                return;
            }
            BeginBeat(beat + 1);
            progress = 0;
        }

        float eased = Mathf.SmoothStep(0, 1, progress);
        introCamera.transform.position = Vector3.Lerp(cameraFromPosition, cameraToPosition, eased);
        introCamera.transform.rotation = Quaternion.Slerp(cameraFromRotation, cameraToRotation, eased);
        introCamera.transform.position += Vector3.up
                * Mathf.Sin(Time.unscaledTime * 1.3f) * 0.018f;
        UpdateDoor(progress);
        UpdateMonster();
        UpdateScreenFlicker();
    }

    private void CreateMaterials()
    {
        bark = MakeMaterial(new Color(0.13f, 0.12f, 0.09f));
        pineNeedles = MakeMaterial(new Color(0.045f, 0.095f, 0.07f));
        wallWood = MakeMaterial(new Color(0.23f, 0.20f, 0.15f));
        darkWood = MakeMaterial(new Color(0.09f, 0.095f, 0.08f));
        metal = MakeMaterial(new Color(0.24f, 0.27f, 0.24f), 0.72f, 0.45f);
        screenGlass = MakeMaterial(new Color(0.008f, 0.025f, 0.02f), 0.08f, 0.82f);
        screenGreen = MakeMaterial(new Color(0.10f, 0.35f, 0.22f));
        screenRed = MakeMaterial(new Color(0.29f, 0.035f, 0.025f));
        monsterSkin = MakeMaterial(new Color(0.55f, 0.45f, 0.25f), 0, 0.1f);
        monsterCloth = MakeMaterial(new Color(0.10f, 0.105f, 0.085f));
        black = MakeMaterial(new Color(0.004f, 0.006f, 0.005f), 0.1f, 0.2f);
        bone = MakeMaterial(new Color(0.78f, 0.72f, 0.56f));
    }

    private Material MakeMaterial(Color color, float metallicValue = 0, float smoothness = 0.25f)
    {
        Shader shader = Shader.Find("Standard");
        if (shader == null) shader = Shader.Find("Unlit/Color");
        Material material = new Material(shader);
        material.color = color;
        if (material.HasProperty("_Metallic")) material.SetFloat("_Metallic", metallicValue);
        if (material.HasProperty("_Glossiness")) material.SetFloat("_Glossiness", smoothness);
        material.enableInstancing = true;
        return material;
    }

    private void CreateLighting()
    {
        GameObject moon = new GameObject("Cold moonlight");
        Light directional = moon.AddComponent<Light>();
        directional.type = LightType.Directional;
        directional.color = new Color(0.54f, 0.64f, 0.68f);
        directional.intensity = 0.48f;
        directional.shadows = LightShadows.Hard;
        moon.transform.rotation = Quaternion.Euler(34, -28, 0);

        GameObject practical = new GameObject("Weak desk bulb");
        practical.transform.position = new Vector3(1.2f, 3.2f, 8.5f);
        Light bulb = practical.AddComponent<Light>();
        bulb.type = LightType.Point;
        bulb.color = new Color(0.95f, 0.58f, 0.25f);
        bulb.intensity = 1.1f;
        bulb.range = 7;
        bulb.shadows = LightShadows.None;

        GameObject crtGlow = new GameObject("CRT glow");
        crtGlow.transform.position = new Vector3(-0.7f, 1.8f, 9.5f);
        screenLight = crtGlow.AddComponent<Light>();
        screenLight.type = LightType.Point;
        screenLight.color = new Color(0.16f, 0.72f, 0.42f);
        screenLight.intensity = 0.05f;
        screenLight.range = 4.5f;
        screenLight.shadows = LightShadows.None;
    }

    private void CreateForest()
    {
        CreateCube("Wet forest earth", new Vector3(0, -0.18f, -9),
                new Vector3(80, 0.35f, 34), bark);
        CreateCube("Narrow muddy path", new Vector3(0, 0.005f, -8),
                new Vector3(2.8f, 0.04f, 32), darkWood);

        float[] treeZ = { -19, -15, -11, -7, -3, 1 };
        float[] treeX = { -5.2f, 5.4f, -6.4f, 6.1f, -5.3f, 5.5f };
        for (int i = 0; i < treeZ.Length; i++)
        {
            float scale = 0.82f + (i % 3) * 0.14f;
            CreateTree(treeX[i], treeZ[i], scale);
            CreateTree(-treeX[i] * 1.45f, treeZ[i] - 1.4f, scale * 0.88f);
        }
        CreateCube("Forest fog bank", new Vector3(0, 0.8f, -3),
                new Vector3(20, 1.4f, 0.2f), MakeMaterial(new Color(0.12f, 0.16f, 0.14f)));
    }

    private void CreateTree(float x, float z, float scale)
    {
        CreatePrimitive("Pine trunk", PrimitiveType.Cylinder,
                new Vector3(x, 2.1f * scale, z),
                new Vector3(0.32f * scale, 2.1f * scale, 0.32f * scale), bark);
        CreatePrimitive("Pine crown lower", PrimitiveType.Sphere,
                new Vector3(x, 4.0f * scale, z),
                new Vector3(2.3f * scale, 3.5f * scale, 2.3f * scale), pineNeedles);
        CreatePrimitive("Pine crown upper", PrimitiveType.Sphere,
                new Vector3(x, 5.4f * scale, z),
                new Vector3(1.55f * scale, 2.7f * scale, 1.55f * scale), pineNeedles);
    }

    private void CreateHouse()
    {
        CreateCube("House front left", new Vector3(-2.55f, 1.5f, 0),
                new Vector3(2.9f, 3, 0.3f), wallWood);
        CreateCube("House front right", new Vector3(2.55f, 1.5f, 0),
                new Vector3(2.9f, 3, 0.3f), wallWood);
        CreateCube("House over the doorway", new Vector3(0, 2.85f, 0),
                new Vector3(2.2f, 0.35f, 0.3f), darkWood);
        CreateGable();
        CreateCube("Left house wall", new Vector3(-4, 1.8f, 6),
                new Vector3(0.3f, 3.6f, 12), wallWood);
        CreateCube("Right house wall", new Vector3(4, 1.8f, 6),
                new Vector3(0.3f, 3.6f, 12), wallWood);
        CreateCube("Back house wall", new Vector3(0, 1.8f, 12),
                new Vector3(8, 3.6f, 0.3f), wallWood);
        CreateCube("Roof interior", new Vector3(0, 3.65f, 6),
                new Vector3(8, 0.25f, 12), darkWood);

        doorPivot = new GameObject("Old creaking door hinge").transform;
        doorPivot.position = new Vector3(-1.05f, 0, 0.16f);
        GameObject door = CreateCube("Heavy wooden door", new Vector3(0, 1.25f, 0),
                new Vector3(2.1f, 2.5f, 0.16f), darkWood);
        door.transform.SetParent(doorPivot, false);
        door.transform.localPosition = new Vector3(1.05f, 1.25f, 0);
        GameObject handle = CreateCube("Door handle", Vector3.zero,
                new Vector3(0.08f, 0.18f, 0.08f), metal);
        handle.transform.SetParent(door.transform, false);
        handle.transform.localPosition = new Vector3(0.68f, 0, -0.1f);

        CreateWindow(new Vector3(3.98f, 2.2f, 4.3f));
        CreateWindow(new Vector3(-3.98f, 2.2f, 8.8f));
    }

    private void CreateGable()
    {
        Mesh mesh = new Mesh();
        mesh.vertices = new[]
        {
            new Vector3(-4, 3, 0), new Vector3(4, 3, 0), new Vector3(0, 5.3f, 0),
            new Vector3(-4, 3, 12), new Vector3(4, 3, 12), new Vector3(0, 5.3f, 12)
        };
        mesh.triangles = new[] { 0, 2, 1, 3, 4, 5 };
        mesh.RecalculateNormals();
        GameObject gable = new GameObject("Triangular timber gables");
        gable.transform.SetParent(transform, false);
        MeshFilter filter = gable.AddComponent<MeshFilter>();
        filter.sharedMesh = mesh;
        MeshRenderer renderer = gable.AddComponent<MeshRenderer>();
        renderer.sharedMaterial = darkWood;
        CreateCube("Left roof slope", new Vector3(-2, 4.1f, 6),
                new Vector3(4.6f, 0.2f, 12.5f), darkWood)
                .transform.rotation = Quaternion.Euler(0, 0, -30);
        CreateCube("Right roof slope", new Vector3(2, 4.1f, 6),
                new Vector3(4.6f, 0.2f, 12.5f), darkWood)
                .transform.rotation = Quaternion.Euler(0, 0, 30);
    }

    private void CreateWindow(Vector3 position)
    {
        CreateCube("Window frame", position, new Vector3(0.12f, 1.4f, 1.7f), metal);
        CreateCube("Window glass", position, new Vector3(0.1f, 1.15f, 1.45f),
                MakeMaterial(new Color(0.045f, 0.10f, 0.12f), 0.2f, 0.8f));
        CreateCube("Window crossbar", position, new Vector3(0.15f, 0.07f, 1.5f), wallWood);
    }

    private void CreateInterior()
    {
        CreateCube("Interior floor", new Vector3(0, -0.02f, 6),
                new Vector3(8, 0.18f, 12), darkWood);
        for (int board = 0; board < 8; board++)
        {
            float x = -3.5f + board;
            CreateCube("Floor board seam", new Vector3(x, 0.078f, 6),
                    new Vector3(0.018f, 0.008f, 11.6f), bark);
        }
        CreateCube("Heavy desk top", new Vector3(0.2f, 0.88f, 10.1f),
                new Vector3(5.2f, 0.18f, 2.5f), wallWood);
        CreateCube("Desk front apron", new Vector3(0.2f, 0.57f, 11.05f),
                new Vector3(4.7f, 0.45f, 0.18f), darkWood);
        CreateCube("Desk left leg", new Vector3(-1.95f, 0.28f, 10.65f),
                new Vector3(0.2f, 0.58f, 0.2f), metal);
        CreateCube("Desk right leg", new Vector3(2.35f, 0.28f, 10.65f),
                new Vector3(0.2f, 0.58f, 0.2f), metal);

        CreateCube("CRT case", new Vector3(-0.85f, 1.92f, 10.0f),
                new Vector3(2.6f, 1.75f, 0.85f), metal);
        CreateCube("CRT glass", new Vector3(-0.85f, 1.92f, 9.55f),
                new Vector3(2.25f, 1.4f, 0.045f), screenGlass);
        CreateCube("CRT lower bezel", new Vector3(-0.85f, 1.12f, 9.52f),
                new Vector3(2.3f, 0.22f, 0.07f), darkWood);
        CreateCube("CRT foot", new Vector3(-0.85f, 1.01f, 10.0f),
                new Vector3(0.65f, 0.12f, 0.55f), metal);
        monitorText = CreateText("CRT screen text", new Vector3(-0.85f, 1.92f, 9.51f),
                Quaternion.Euler(0, 180, 0), 0.052f, Color.green);

        CreateCube("ThinkPad screen shell", new Vector3(1.75f, 1.65f, 9.1f),
                new Vector3(1.65f, 1.22f, 0.14f), darkWood);
        CreateCube("ThinkPad screen", new Vector3(1.75f, 1.65f, 9.015f),
                new Vector3(1.46f, 1.02f, 0.025f), screenGlass);
        CreateCube("ThinkPad base", new Vector3(1.75f, 0.99f, 9.55f),
                new Vector3(1.9f, 0.1f, 1.0f), metal);
        TextMesh logo = CreateText("ThinkPad logo", new Vector3(1.75f, 1.65f, 8.99f),
                Quaternion.Euler(0, 180, 0), 0.055f, new Color(0.88f, 0.86f, 0.78f));
        logo.text = "THINKPAD  T480";
        CreateCube("Parrot USB stick", new Vector3(-3.0f, 1.35f, 4.4f),
                new Vector3(0.34f, 0.10f, 0.12f), screenGreen);
        TextMesh usbLabel = CreateText("Parrot USB label",
                new Vector3(-3.0f, 1.35f, 4.325f), Quaternion.Euler(0, 180, 0),
                0.025f, Color.white);
        usbLabel.text = "PARROT";

        CreateCube("Old bookcase", new Vector3(-3.25f, 1.45f, 5.0f),
                new Vector3(1.15f, 2.9f, 0.65f), darkWood);
        for (int shelf = 0; shelf < 4; shelf++)
        {
            CreateCube("Bookcase shelf", new Vector3(-3.25f, 0.55f + shelf * 0.68f, 4.62f),
                    new Vector3(1.08f, 0.07f, 0.72f), wallWood);
        }
    }

    private void CreateCamera()
    {
        GameObject cameraObject = new GameObject("First-person intro camera");
        introCamera = cameraObject.AddComponent<Camera>();
        introCamera.fieldOfView = 64;
        introCamera.nearClipPlane = 0.08f;
        introCamera.farClipPlane = 60;
        introCamera.allowHDR = false;
        introCamera.allowMSAA = false;
        cameraObject.tag = "MainCamera";
        cameraObject.transform.position = new Vector3(0, 1.65f, -20);
    }

    private void CreateMonster()
    {
        monster = new GameObject("The yellowed figure").transform;
        monster.position = new Vector3(-1.85f, 0, 5.5f);
        CreatePrimitive("Figure's coat", PrimitiveType.Capsule,
                new Vector3(-1.85f, 1.05f, 5.5f),
                new Vector3(0.92f, 1.42f, 0.55f), monsterCloth, monster);
        monsterHead = CreatePrimitive("Yellowed head", PrimitiveType.Sphere,
                new Vector3(-1.85f, 2.42f, 5.48f),
                new Vector3(0.62f, 0.78f, 0.54f), monsterSkin, monster).transform;
        CreatePrimitive("Left black eye", PrimitiveType.Sphere,
                new Vector3(-2.05f, 2.49f, 5.20f),
                new Vector3(0.15f, 0.20f, 0.07f), black, monster);
        CreatePrimitive("Right black eye", PrimitiveType.Sphere,
                new Vector3(-1.65f, 2.49f, 5.20f),
                new Vector3(0.15f, 0.20f, 0.07f), black, monster);
        CreateCube("Open mouth", new Vector3(-1.85f, 2.19f, 5.19f),
                new Vector3(0.34f, 0.13f, 0.06f), black).transform.SetParent(monster, true);
        for (int tooth = 0; tooth < 5; tooth++)
        {
            float x = -2.0f + tooth * 0.075f;
            CreateCube("Uneven teeth", new Vector3(x, 2.20f, 5.15f),
                    new Vector3(0.035f, 0.07f, 0.025f), bone).transform.SetParent(monster, true);
        }
        CreatePrimitive("Left hanging arm", PrimitiveType.Capsule,
                new Vector3(-2.42f, 0.95f, 5.48f),
                new Vector3(0.23f, 0.84f, 0.23f), monsterCloth, monster);
        CreatePrimitive("Right hanging arm", PrimitiveType.Capsule,
                new Vector3(-1.28f, 0.95f, 5.48f),
                new Vector3(0.23f, 0.84f, 0.23f), monsterCloth, monster);
        monster.gameObject.SetActive(false);
    }

    private void CreateAudio()
    {
        audioSource = gameObject.AddComponent<AudioSource>();
        audioSource.spatialBlend = 0;
        audioSource.playOnAwake = false;
        bootBeep = MakeTone(740, 0.09f);
        doorBang = MakeBang();
    }

    private AudioClip MakeTone(float frequency, float duration)
    {
        const int sampleRate = 22050;
        int samples = Mathf.CeilToInt(sampleRate * duration);
        AudioClip clip = AudioClip.Create("Short boot beep", samples, 1, sampleRate, false);
        float[] data = new float[samples];
        for (int i = 0; i < samples; i++)
        {
            float time = i / (float)sampleRate;
            float envelope = Mathf.Clamp01((duration - time) * 16);
            data[i] = Mathf.Sin(2 * Mathf.PI * frequency * time) * envelope * 0.22f;
        }
        clip.SetData(data, 0);
        return clip;
    }

    private AudioClip MakeBang()
    {
        const int sampleRate = 22050;
        const float duration = 0.42f;
        int samples = Mathf.CeilToInt(sampleRate * duration);
        AudioClip clip = AudioClip.Create("Distant door slam", samples, 1, sampleRate, false);
        float[] data = new float[samples];
        uint random = 17;
        for (int i = 0; i < samples; i++)
        {
            float time = i / (float)sampleRate;
            random = random * 1664525u + 1013904223u;
            float noise = ((random >> 8) / 8388608f - 1) * 0.12f;
            float thud = Mathf.Sin(2 * Mathf.PI * 68 * time) * Mathf.Exp(-17 * time);
            data[i] = (thud + noise * Mathf.Exp(-28 * time)) * 0.55f;
        }
        clip.SetData(data, 0);
        return clip;
    }

    private void CreateGuiStyles()
    {
        captionStyle = new GUIStyle(GUI.skin.box)
        {
            alignment = TextAnchor.MiddleCenter,
            fontSize = 20,
            wordWrap = true
        };
        captionStyle.normal.textColor = new Color(0.92f, 0.88f, 0.78f);
        speechStyle = new GUIStyle(captionStyle)
        {
            fontSize = 25,
            fontStyle = FontStyle.Bold
        };
        speechStyle.normal.textColor = new Color(0.94f, 0.91f, 0.82f);
        skipStyle = new GUIStyle(GUI.skin.button)
        {
            fontSize = 16,
            fontStyle = FontStyle.Bold
        };
    }

    private void BeginBeat(int nextBeat)
    {
        beat = nextBeat;
        beatStartedAt = Time.unscaledTime;
        cameraFromPosition = introCamera.transform.position;
        cameraFromRotation = introCamera.transform.rotation;
        CameraTarget(beat, out cameraToPosition, out Vector3 lookAt);
        cameraToRotation = Quaternion.LookRotation(lookAt - cameraToPosition);
        SetScreenText(beat);

        if (beat == Desk) StartCoroutine(PlayBootBeeps());
        if (beat == DoorSlam && audioSource != null) audioSource.PlayOneShot(doorBang);
        if (beat == MonsterReveal) monster.gameObject.SetActive(true);
    }

    private void CameraTarget(int scene, out Vector3 position, out Vector3 lookAt)
    {
        switch (scene)
        {
            case Forest:
                position = new Vector3(0, 1.65f, -14.5f);
                lookAt = new Vector3(0, 1.4f, -3);
                break;
            case House:
                position = new Vector3(0, 1.65f, 2.2f);
                lookAt = new Vector3(0, 1.45f, 8.5f);
                break;
            case SearchParrot:
                position = new Vector3(-2.0f, 1.65f, 6.2f);
                lookAt = new Vector3(-3.0f, 1.4f, 4.5f);
                break;
            case DoorSlam:
                position = new Vector3(0, 1.65f, 4.4f);
                lookAt = new Vector3(0, 1.5f, 0);
                break;
            case MonsterReveal:
                position = new Vector3(0.35f, 1.65f, 7.1f);
                lookAt = new Vector3(-1.8f, 1.75f, 5.4f);
                break;
            case FallIntoScreen:
                position = new Vector3(-0.8f, 1.65f, 8.95f);
                lookAt = new Vector3(-0.85f, 1.85f, 9.5f);
                break;
            default:
                position = new Vector3(0, 1.65f, 7.1f);
                lookAt = new Vector3(-0.65f, 1.7f, 9.7f);
                break;
        }
    }

    private void SetScreenText(int scene)
    {
        switch (scene)
        {
            case Desk:
                monitorText.text = "NO SIGNAL";
                monitorText.color = new Color(0.3f, 0.55f, 0.38f);
                screenLight.intensity = 0.08f;
                break;
            case Phoenix:
                monitorText.text = "PHOENIX DIAGNOSTICS\nSYSTEM CHECK     PASS\nMEMORY TEST      PASS\nBOOT DEVICE      READY";
                monitorText.color = new Color(0.28f, 0.9f, 0.54f);
                screenLight.intensity = 0.32f;
                break;
            case Debian:
                monitorText.text = "Debian GNU/Linux\nXFCE SESSION STARTING\nLoading local desktop...";
                monitorText.color = new Color(0.88f, 0.84f, 0.72f);
                screenLight.intensity = 0.35f;
                break;
            case Password:
                monitorText.text = "night-house login\nPassword:  ********";
                monitorText.color = new Color(0.56f, 0.93f, 0.67f);
                screenLight.intensity = 0.26f;
                break;
            case ParrotBoot:
                monitorText.text = "PARROT OS\nDESKTOP READY\nLOCAL SESSION";
                monitorText.color = new Color(0.45f, 0.95f, 0.67f);
                screenLight.intensity = 0.38f;
                break;
            case SignalSearch:
                monitorText.text = "LOCAL SIGNAL SEARCH\nSEARCHING HOUSE FILES...\nECHO DETECTED: BASEMENT\nSOURCE: LOCAL / OFFLINE";
                monitorText.color = new Color(0.65f, 0.92f, 0.68f);
                screenLight.intensity = 0.4f;
                break;
            case KernelPanic:
                monitorText.text = "KERNEL PANIC\nSYSTEM HALTED\nLOCAL SESSION LOST";
                monitorText.color = new Color(1f, 0.3f, 0.18f);
                screenLight.color = new Color(1f, 0.06f, 0.025f);
                screenLight.intensity = 0.7f;
                break;
            case FallIntoScreen:
                monitorText.text = "LOOK AT THE COMPUTER.";
                monitorText.color = Color.white;
                screenLight.color = new Color(0.2f, 0.95f, 0.55f);
                screenLight.intensity = 1.2f;
                break;
        }
    }

    private void UpdateDoor(float progress)
    {
        if (doorPivot == null) return;
        float open = beat == House ? Mathf.SmoothStep(0, 1, progress)
                : beat < House ? 0
                : beat < DoorSlam ? 1
                : beat == DoorSlam ? 1 - Mathf.SmoothStep(0, 1, progress) : 0;
        doorPivot.localRotation = Quaternion.Euler(0, -96 * open, 0);
    }

    private void UpdateMonster()
    {
        if (monster == null || !monster.gameObject.activeSelf) return;
        float breath = 1 + Mathf.Sin(Time.unscaledTime * 1.2f) * 0.012f;
        monsterHead.localScale = new Vector3(0.62f * breath, 0.78f / breath, 0.54f);
    }

    private void UpdateScreenFlicker()
    {
        if (screenLight == null || beat != KernelPanic) return;
        screenLight.intensity = (Time.frameCount % 8 < 3) ? 0.72f : 0.12f;
    }

    private IEnumerator PlayBootBeeps()
    {
        yield return new WaitForSecondsRealtime(0.12f);
        audioSource.PlayOneShot(bootBeep);
        yield return new WaitForSecondsRealtime(0.2f);
        audioSource.PlayOneShot(bootBeep);
        yield return new WaitForSecondsRealtime(0.2f);
        audioSource.PlayOneShot(bootBeep);
    }

    private void CompleteIntro()
    {
        finished = true;
        onIntroComplete.Invoke();
    }

    private void OnGUI()
    {
        float width = Screen.width;
        float height = Screen.height;
        GUI.Box(new Rect(width * 0.05f, height * 0.84f, width * 0.79f, height * 0.09f),
                finished ? "Intro lõppes." : Captions[Mathf.Max(beat, 0)], captionStyle);
        if (beat == MonsterReveal && !finished)
        {
            GUI.Box(new Rect(width * 0.25f, height * 0.12f, width * 0.58f, height * 0.09f),
                    "LOOK AT THE COMPUTER.", speechStyle);
        }
        if (!finished && GUI.Button(new Rect(width * 0.86f, height * 0.84f,
                    width * 0.10f, height * 0.09f), "SKIP", skipStyle))
        {
            CompleteIntro();
        }
    }

    private GameObject CreatePrimitive(string name, PrimitiveType type,
                                       Vector3 position, Vector3 scale,
                                       Material material, Transform parent = null)
    {
        GameObject item = GameObject.CreatePrimitive(type);
        item.name = name;
        item.transform.position = position;
        item.transform.localScale = scale;
        if (parent != null) item.transform.SetParent(parent, true);
        Renderer renderer = item.GetComponent<Renderer>();
        renderer.sharedMaterial = material;
        Collider collider = item.GetComponent<Collider>();
        if (collider != null) collider.enabled = false;
        return item;
    }

    private GameObject CreateCube(string name, Vector3 position, Vector3 scale,
                                  Material material)
    {
        return CreatePrimitive(name, PrimitiveType.Cube, position, scale, material);
    }

    private TextMesh CreateText(string name, Vector3 position, Quaternion rotation,
                                float characterSize, Color color)
    {
        GameObject textObject = new GameObject(name);
        textObject.transform.position = position;
        textObject.transform.rotation = rotation;
        TextMesh text = textObject.AddComponent<TextMesh>();
        text.fontSize = 42;
        text.characterSize = characterSize;
        text.anchor = TextAnchor.MiddleCenter;
        text.alignment = TextAlignment.Center;
        text.color = color;
        return text;
    }
}
