/**
 * Entry page of the glb and gltf previewer.
 *
 * The stage module owns the renderer, the scene, the drawer hooks and the probes; this page only
 * parses the gltf container and hands the loaded scene over, so a glb never depends on the stl
 * page and both keep exactly the same rendering behaviour.
 */
import { GLTFLoader } from '../vendor/GLTFLoader.js';
import { bindClips, glbLog, mountRoot, notifyReady, run, setHint } from '../core/stage.js';

glbLog('module started, page=gltf');
window.__glbModule = true;

// A glb carries its own scene graph and clips, an unparsable file names its reason on screen
function bootGlb(buffer) {
    const loader = new GLTFLoader();
    loader.parse(
        buffer,
        '',
        (gltf) => {
            mountRoot(gltf.scene);
            // A model that ships clips gets a mixer and the host shows its timeline
            const clips = (gltf && gltf.animations) || [];
            bindClips(clips);
            notifyReady();
        },
        (e) => {
            const msg = e && e.message ? e.message : String(e);
            setHint('模型解析失败\n' + msg);
            if (window.BaiGlb && BaiGlb.log)
                BaiGlb.log('parse failed: ' + msg);
        },
    );
}

run(bootGlb);

// by Crysta