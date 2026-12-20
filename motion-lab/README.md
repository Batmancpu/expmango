# BR Motion Lab for ChatGPT

## Planning with Apple TV and Android recordings

Start with the [planning assignment](glass/PLANNER.md). Paste this in the ChatGPT conversation that has the recordings.

```text
Planning only for Batmancpu/Player on main. Use the Apple TV app and brrPlayer phone recordings available in this chat.

Read and execute the planning assignment at https://github.com/Batmancpu/expmango/blob/main/motion-lab/glass/PLANNER.md including its linked guides. Inspect EXP Mango as the central reusable Android engine. Plan shared code there and integration in Player. Keep EXP Mango read-only during planning.

Inspect every relevant recording, compare it with current Player source and identify missed interactions beyond my examples. Design a coherent original Android glass experience with measurable motion, optics and accessibility targets.

Save and verify the complete plan and NEXT_AGENT_PROMPT.md in Batmancpu/Player under docs/phone-parity/glass-experience/. Return the commit, plan link, recording gaps and the full implementation prompt in one copyable block. Do not implement, change workflows or release anything in this pass.
```

## General use

In a new chat with GitHub access, paste the following and specify your target repository and task.

> Read https://github.com/Batmancpu/expmango/blob/main/motion-lab/SKILL.md and follow it for this task. Use EXP Mango as the tooling source only. Work in my named target repository within my requested scope. Report the exact motion evidence and unresolved differences.

This is a manually invoked workflow. No keyboard runtime dependencies. Keep private recordings outside Git and CI. The scripts and references reside here so another project can use them without a permanent dependency. See [the workflow](SKILL.md).

## Included sources

- [Reanimate](upstream/reanimate/SKILL.md) by Niaz Morshed at https://github.com/NiazMorshed2007/reanimate/tree/3f7a55a2986a84ca2173e86ee9127eefe31d046d/skills/reanimate (MIT, license alongside). Browser capture and comparison, optional Bun and Playwright. Use its analysis and verification references for native work. Browser instrumentation does not capture Android.
- [UI Animation](upstream/ui-animation/SKILL.md) by Matthew Blode at https://github.com/mblode/agent-skills/tree/f95cf3bbeb2991b7ca69cf5c3225af8c079335b4/skills/ui-animation (MIT, LICENSE.md alongside, eval fixtures omitted). Includes the reverse engineering workflow and extraction, tracking and fitting scripts.

Treat upstream material as reference. Review scripts and dependencies before running in an isolated environment. No automatic installation, remote uploads or access to credentials. Use bash explicitly for shell scripts. The upstream tools have separate dependencies and were not runtime verified here.

## Local measurement

From motion-lab, run python3 test_compare.py. For a constant-rate 30 fps synthetic clip with FFmpeg and Python OpenCV, NumPy and SciPy available, an example analysis is

```sh
D=upstream/ui-animation/scripts
python3 "$D/extract_frames.py" sample.mp4 /tmp/motion-pass --fps 30
python3 "$D/track_motion.py" /tmp/motion-pass --bbox 0,0,320,240
python3 "$D/fit_curves.py" /tmp/motion-pass/metrics.json --fps 30
```

Adjust rate and crop to the actual input. Inspect segmentation visually. Preserve original frame timestamps for variable-rate media. A fit from resampled frames is exploratory.

For synchronized data, independently annotate both clips or export measured outlines from tests. Convert to CSV manually or with a target-specific adapter. Raw metrics.json is not CSV. Example columns are ms,width,highlightX. Normalize lengths by resting control width and positions relative to the same anchor. Begin at the trigger and use the same observation window through settling. No time stretching. Example only

```sh
python3 compare.py reference.csv candidate.csv 42 width=0.03 highlightX=0.05
```

Choose tolerances and maximum gap before testing. The tool linearly interpolates between observations and checks peak absolute error at the union of sample times. Exit 0 means measured channels within limits, 1 means mismatch. Invalid input raises an error. Sparse or inaccurate tracking can hide defects. Always inspect frames.