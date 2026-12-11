"""Overview picture of the speaker comparison: similarity over time and the ayah-by-ayah voice matrix."""
import matplotlib

matplotlib.use('Agg')
import matplotlib.pyplot as plt
import numpy as np

from decode import RATE, WINDOW

COLORS = {1: 'tab:blue', 65: 'tab:orange'}


def smooth(values, width=5):
    return np.convolve(values, np.ones(width) / width, mode='same')


def draw(path, starts, models, spans, matrix):
    """`models` maps a model name to its scores, control bands and cluster labels; `spans` maps the two reported
    ayahs to their published (start_s, end_s), which are locating references only."""
    figure, axes = plt.subplots(3, 1, figsize=(14, 13), constrained_layout=True)
    minutes = (starts + WINDOW / 2) / RATE / 60
    for axis, (name, data) in zip(axes[:2], models.items()):
        for ayah, color in COLORS.items():
            low, high = data['band'][ayah]
            axis.axhspan(low, high, color=color, alpha=.10)
            axis.plot(minutes, data['scores'][ayah], color=color, alpha=.25, lw=.7)
            axis.plot(minutes, smooth(data['scores'][ayah]), color=color, lw=1.6, label=f'similarity to ayah {ayah}')
        for begin, end in spans.values():
            axis.axvspan(begin / 60, end / 60, color='black', alpha=.15)
        axis.scatter(minutes, np.full(minutes.size, axis.get_ylim()[0]), c=data['labels'], cmap='coolwarm',
                     marker='|', s=60, clip_on=False)
        axis.set_title(f'{name}: cosine similarity over time (bands: 5th to 95th percentile of other Al-Kurdi '
                       'surahs; bottom strip: 2-means cluster; grey: ayahs 1 and 65)')
        axis.set_xlabel('minutes into the recording')
        axis.legend(loc='lower right')
    image = axes[2].imshow(matrix, origin='lower', cmap='viridis', vmin=np.nanpercentile(matrix, 1), vmax=1)
    axes[2].set_title(f'{next(iter(models))}: voice similarity between every pair of ayahs (blank: shorter than one window)')
    axes[2].set_xlabel('ayah')
    axes[2].set_ylabel('ayah')
    figure.colorbar(image, ax=axes[2], shrink=.8)
    figure.savefig(path, dpi=110)
    plt.close(figure)
