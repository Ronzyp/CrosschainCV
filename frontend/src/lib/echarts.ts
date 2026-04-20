import { use } from 'echarts/core'
import { CanvasRenderer } from 'echarts/renderers'
import { BarChart, GraphChart, HeatmapChart, LinesChart, SankeyChart, ScatterChart } from 'echarts/charts'
import { GraphicComponent, GridComponent, LegendComponent, TitleComponent, TooltipComponent, VisualMapComponent } from 'echarts/components'

use([
  CanvasRenderer,
  BarChart,
  GraphChart,
  HeatmapChart,
  LinesChart,
  SankeyChart,
  ScatterChart,
  GraphicComponent,
  GridComponent,
  TooltipComponent,
  TitleComponent,
  VisualMapComponent,
  LegendComponent,
])
