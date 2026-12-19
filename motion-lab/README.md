# BR Motion Lab for ChatGPT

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