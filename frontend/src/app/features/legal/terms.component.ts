import { Component } from '@angular/core';
import { RouterLink } from '@angular/router';
import { IconComponent } from '../../shared/components/icon.component';

@Component({
  selector: 'ap-terms',
  standalone: true,
  imports: [RouterLink, IconComponent],
  template: `
    <div class="legal-page">
      <div class="card">
        <a routerLink="/" class="back"><ap-icon name="arrow-right" [size]="16" /> Voltar</a>
        <img class="logo" src="/assets/branding/agropulso-logo.png" alt="AgroPulso">
        <h1>Termos de Uso</h1>
        <p class="updated">Última atualização: 27 de novembro de 2026</p>

        <p>Ao acessar e utilizar a AgroPulso, você concorda com estes termos. Leia com atenção.</p>

        <h2>1. Descrição do serviço</h2>
        <p>A AgroPulso é uma plataforma de monitoramento climático e agronômico que exibe indicadores (GDD, estresse térmico, déficit hídrico), previsões e alertas para os talhões cadastrados pelos usuários.</p>

        <h2>2. Cadastro e acesso</h2>
        <p>Para usar a plataforma é necessário criar uma conta com e-mail e senha válidos ou autenticar-se via conta Google. Você é responsável pela veracidade dos dados informados e pela segurança de suas credenciais.</p>

        <h2>3. Uso adequado</h2>
        <p>Você se compromete a: não usar a plataforma para atividades ilegais, não tentar acessar contas ou dados de outros usuários, não sobrecarregar os servidores e não utilizar dados climáticos para decisões críticas sem validação profissional.</p>

        <h2>4. Dados climáticos</h2>
        <p>Os dados são obtidos de fontes públicas e podem sofrer atrasos ou falhas. Indicadores e alertas são <strong>informativos</strong> e não substituem a orientação de um engenheiro agrônomo ou acompanhamento técnico em campo.</p>

        <h2>5. Propriedade intelectual</h2>
        <p>Os textos, layout, identidade visual, ícones e código da plataforma são de propriedade da AgroPulso e não podem ser copiados ou redistribuídos sem autorização.</p>

        <h2>6. Disponibilidade</h2>
        <p>A plataforma pode passar por manutenção ou instabilidade. Não garantimos disponibilidade contínua. Na versão gratuita, os serviços podem ser suspensos temporariamente por inatividade.</p>

        <h2>7. Conta e exclusão</h2>
        <p>Você pode solicitar o encerramento da sua conta e a exclusão dos seus dados a qualquer momento, conforme a Política de Privacidade e a LGPD.</p>

        <h2>8. Alterações nos termos</h2>
        <p>Podemos atualizar estes termos. A versão vigente estará sempre disponível nesta página, com a data da última atualização.</p>

        <h2>9. Legislação aplicável</h2>
        <p>Estes termos são regidos pela legislação brasileira, incluindo a LGPD (Lei nº 13.709/2018) e o Código Civil.</p>

        <h2>10. Contato</h2>
        <p>Dúvidas: <a href="mailto:diogo.dvs.white@gmail.com">diogo.dvs.white@gmail.com</a></p>

        <p class="footer">AgroPulso — Monitoramento Vital do Solo e Clima. Tecnologia a favor do campo.</p>
      </div>
    </div>
  `,
  styles: [`
    .legal-page { min-height:100vh; background:var(--color-background); padding:32px 16px 60px; }
    .card { max-width:820px; margin:0 auto; background:#fff; border:1px solid var(--color-border);
      border-radius:var(--radius-lg); padding:32px 40px; box-shadow:var(--shadow-sm); }
    .back { display:inline-flex; align-items:center; gap:6px; color:var(--color-text-secondary);
      text-decoration:none; font-size:13px; margin-bottom:20px; }
    .back ap-icon { transform:rotate(180deg); }
    .logo { display:block; height:54px; margin:0 auto 18px; }
    h1 { color:var(--color-primary); text-align:center; font-size:28px; }
    .updated { text-align:center; color:var(--color-text-secondary); font-size:12px; margin-bottom:26px; }
    h2 { color:var(--color-primary); font-size:17px; margin:24px 0 8px; }
    p { color:var(--color-text); line-height:1.7; font-size:14px; }
    a { color:var(--color-primary-light); }
    .footer { margin-top:30px; padding-top:18px; border-top:1px solid var(--color-border);
      text-align:center; color:var(--color-text-secondary); font-size:12px; }
  `]
})
export class TermsComponent {}
