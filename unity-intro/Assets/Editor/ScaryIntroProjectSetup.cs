using System.IO;
using UnityEditor;
using UnityEditor.Build.Reporting;
using UnityEditor.SceneManagement;
using UnityEngine;
using UnityEngine.SceneManagement;

[InitializeOnLoad]
internal static class ScaryIntroProjectSetup
{
    private const string ScenePath = "Assets/Scenes/ScaryIntro.unity";

    static ScaryIntroProjectSetup()
    {
        EditorApplication.delayCall += EnsureIntroScene;
    }

    [MenuItem("ALFRED/Prepare Unity 3D Intro")]
    private static void PrepareIntro()
    {
        EnsureIntroScene();
        EditorSceneManager.OpenScene(ScenePath);
    }

    [MenuItem("ALFRED/Build Android Intro APK")]
    private static void BuildAndroidIntro()
    {
        EnsureIntroScene();
        if (EditorUserBuildSettings.activeBuildTarget != BuildTarget.Android
                && !EditorUserBuildSettings.SwitchActiveBuildTarget(
                        BuildTargetGroup.Android, BuildTarget.Android))
        {
            Debug.LogError("Unity could not switch to the Android build target.");
            return;
        }

        PlayerSettings.productName = "ALFRED SHOT S2 Unity Intro";
        PlayerSettings.applicationIdentifier = "ee.alfredgames.shots2.unityintro";
        PlayerSettings.defaultInterfaceOrientation = UIOrientation.LandscapeLeft;
        PlayerSettings.Android.minSdkVersion = AndroidSdkVersions.AndroidApiLevel23;
        PlayerSettings.Android.targetArchitectures = AndroidArchitecture.ARM64;
        EditorUserBuildSettings.buildAppBundle = false;

        const string output = "Build/AlfredShotS2-Unity-Intro.apk";
        Directory.CreateDirectory("Build");
        BuildPlayerOptions options = new BuildPlayerOptions
        {
            scenes = new[] { ScenePath },
            locationPathName = output,
            target = BuildTarget.Android,
            options = BuildOptions.None
        };
        BuildReport report = BuildPipeline.BuildPlayer(options);
        if (report.summary.result != BuildResult.Succeeded)
        {
            Debug.LogError("Unity intro build failed: " + report.summary.result);
            return;
        }
        Debug.Log("Unity intro APK created at " + Path.GetFullPath(output));
    }

    private static void EnsureIntroScene()
    {
        Directory.CreateDirectory("Assets/Scenes");
        if (!File.Exists(ScenePath))
        {
            Scene scene = EditorSceneManager.NewScene(
                    NewSceneSetup.EmptyScene, NewSceneMode.Single);
            GameObject bootstrap = new GameObject("Scary first-person intro");
            bootstrap.AddComponent<ScaryIntroBootstrap>();
            EditorSceneManager.SaveScene(scene, ScenePath);
        }

        EditorBuildSettings.scenes = new[]
        {
            new EditorBuildSettingsScene(ScenePath, true)
        };
    }
}
