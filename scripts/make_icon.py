"""LotoLab's app icon, in Nova 2's app icon family (Nova_Visuals' tools/app_icon.py, copied beside this file as
scripts/app_icon.py): on black, a lottery ball drawn in one light grey line with a 7 on it, a clay bar under it, and the
light's small bright point on the ball's rim.

Writes, from the repository root (needs numpy and Pillow):
  app/src/main/res/mipmap-*dpi/        the adaptive icon's layers (ic_launcher_{background,foreground}.webp)
  app/src/main/res/drawable/           the themed-icon silhouette (ic_launcher_monochrome.xml)
  assets/icon.webp                     the master picture, 1024 x 1024

    python3 scripts/make_icon.py
"""
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import app_icon as A  # noqa: E402

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))


def main():
    A.write_res('loto', os.path.join(ROOT, 'app/src/main/res'))
    A.render('loto', 1024).convert('RGB').save(os.path.join(ROOT, 'assets/icon.webp'), quality=92)


if __name__ == '__main__':
    main()
