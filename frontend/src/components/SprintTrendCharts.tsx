import type { SprintReportDailyProgress } from '../services/api';

type Props = {
  progress: SprintReportDailyProgress[];
};

type ChartPoint = {
  x: number;
  y: number;
  value: number;
  date: string;
};

const WIDTH = 680;
const HEIGHT = 250;
const LEFT = 48;
const RIGHT = 18;
const TOP = 18;
const BOTTOM = 42;

function buildPoints(
  progress: SprintReportDailyProgress[],
  getValue: (item: SprintReportDailyProgress) => number | null,
  maxValue: number
): ChartPoint[] {
  const chartWidth = WIDTH - LEFT - RIGHT;
  const chartHeight = HEIGHT - TOP - BOTTOM;

  return progress.map((item, index) => {
    const value = getValue(item) ?? 0;

    return {
      x: LEFT + (progress.length <= 1
        ? chartWidth / 2
        : (index / (progress.length - 1)) * chartWidth),
      y: TOP + chartHeight - (value / maxValue) * chartHeight,
      value,
      date: item.date
    };
  });
}

function linePath(points: ChartPoint[]): string {
  return points.map((point, index) =>
    `${index === 0 ? 'M' : 'L'} ${point.x} ${point.y}`
  ).join(' ');
}

function formatDate(value: string): string {
  const date = new Date(`${value}T00:00:00`);
  return date.toLocaleDateString(undefined, {
    month: 'short',
    day: 'numeric'
  });
}

function TrendChart({
  title,
  description,
  progress,
  series
}: {
  title: string;
  description: string;
  progress: SprintReportDailyProgress[];
  series: {
    label: string;
    colorClass: string;
    getValue: (item: SprintReportDailyProgress) => number | null;
  }[];
}) {
  const values = progress.flatMap(item =>
    series.map(entry => entry.getValue(item) ?? 0)
  );

  const rawMax = Math.max(0, ...values);
  const maxValue = rawMax > 0 ? Math.ceil(rawMax * 1.15) : 1;
  const chartHeight = HEIGHT - TOP - BOTTOM;

  const pointsBySeries = series.map(entry =>
    buildPoints(progress, entry.getValue, maxValue)
  );

  const yTicks = [0, 1, 2, 3, 4].map(index => ({
    value: maxValue * (index / 4),
    y: TOP + chartHeight - chartHeight * (index / 4)
  }));

  const dateIndexes = [...new Set([
    0,
    Math.floor((progress.length - 1) / 2),
    progress.length - 1
  ])];

  return (
    <section className="sprint-trend-card">
      <div className="sprint-trend-heading">
        <div>
          <h4>{title}</h4>
          <p className="muted">{description}</p>
        </div>
      </div>

      <div className="sprint-trend-chart">
        <svg
          viewBox={`0 0 ${WIDTH} ${HEIGHT}`}
          role="img"
          aria-label={`${title} chart`}
          preserveAspectRatio="xMidYMid meet"
        >
          {yTicks.map(tick => (
            <g key={tick.value}>
              <line
                x1={LEFT}
                y1={tick.y}
                x2={WIDTH - RIGHT}
                y2={tick.y}
                className="sprint-chart-grid"
              />
              <text
                x={LEFT - 10}
                y={tick.y + 4}
                textAnchor="end"
                className="sprint-chart-axis-label"
              >
                {Number(tick.value.toFixed(1))}
              </text>
            </g>
          ))}

          {pointsBySeries.map((points, seriesIndex) => (
            <g key={series[seriesIndex].label}>
              <path
                d={linePath(points)}
                className={`sprint-chart-line ${series[seriesIndex].colorClass}`}
              />
              {points.map((point, pointIndex) => (
                <circle
                  key={`${point.date}-${pointIndex}`}
                  cx={point.x}
                  cy={point.y}
                  r="3.5"
                  className={`sprint-chart-point ${series[seriesIndex].colorClass}`}
                >
                  <title>
                    {formatDate(point.date)}: {series[seriesIndex].label} — {point.value} points
                  </title>
                </circle>
              ))}
            </g>
          ))}

          {dateIndexes.map(index => (
            <text
              key={index}
              x={pointsBySeries[0][index].x}
              y={HEIGHT - 12}
              textAnchor={
                index === 0 ? 'start'
                  : index === progress.length - 1 ? 'end'
                  : 'middle'
              }
              className="sprint-chart-axis-label"
            >
              {formatDate(progress[index].date)}
            </text>
          ))}
        </svg>
      </div>

      <div className="sprint-trend-legend">
        {series.map(entry => (
          <span key={entry.label}>
            <i className={entry.colorClass} />
            {entry.label}
          </span>
        ))}
      </div>
    </section>
  );
}

export default function SprintTrendCharts({ progress }: Props) {
  if (progress.length === 0) {
    return (
      <div className="sprint-trend-empty">
        <h3>Sprint trend charts</h3>
        <p className="muted">
          Daily trend data is unavailable for this sprint because a historical
          commitment baseline or progress timeline was not recorded.
        </p>
      </div>
    );
  }

  return (
    <div className="sprint-trend-section">
      <div className="sprint-trend-section-heading">
        <h3>Sprint trend analysis</h3>
        <p className="muted">
          Historical daily progress based on sprint commitment and recorded changes.
        </p>
      </div>

      <div className="sprint-trend-grid">
        <TrendChart
          title="Burndown"
          description="Remaining work compared with the ideal trend."
          progress={progress}
          series={[
            {
              label: 'Actual remaining',
              colorClass: 'sprint-chart-actual',
              getValue: item => item.remainingStoryPoints
            },
            {
              label: 'Ideal remaining',
              colorClass: 'sprint-chart-ideal',
              getValue: item => item.idealRemainingStoryPoints
            }
          ]}
        />

        <TrendChart
          title="Burnup"
          description="Completed work and total sprint scope."
          progress={progress}
          series={[
            {
              label: 'Completed',
              colorClass: 'sprint-chart-completed',
              getValue: item => item.completedStoryPoints
            },
            {
              label: 'Total scope',
              colorClass: 'sprint-chart-scope',
              getValue: item => item.totalScopeStoryPoints
            }
          ]}
        />
      </div>
    </div>
  );
}
