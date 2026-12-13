import { Notice, PageHeader, Panel } from "@/shared/ui";

export default function QuestionnaireClosurePage() {
  return <>
    <PageHeader eyebrow="Proceso de cierre" title="Cierre de cuestionarios" description="Cómo se cierran los cuestionarios que superan sus plazos." />
    <Panel title="Funcionamiento">
      <Notice tone="info" title="Cierre por vencimiento">El backend controla los plazos de cada cuestionario cuando el candidato accede, responde o finaliza un bloque. Si venció el plazo para iniciarlo o para completarlo, el cuestionario pasa a estado vencido y se informa al candidato.</Notice>
    </Panel>
  </>;
}
