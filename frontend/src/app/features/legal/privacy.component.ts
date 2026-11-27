import { Component } from '@angular/core';
import { RouterLink } from '@angular/router';
import { IconComponent } from '../../shared/components/icon.component';

@Component({
  selector: 'ap-privacy',
  standalone: true,
  imports: [RouterLink, IconComponent],
  template: `
    <div class="legal-page">
      <div class="card">
        <a routerLink="/" class="back"><ap-icon name="arrow-right" [size]="16" /> Voltar</a>
        <img class="logo" src="/assets/branding/agropulso-logo.png" alt="AgroPulso">
        <h1>Política de Privacidade</h1>
        <p class="updated">Última atualização: 27 de novembro de 2026</p>

        <p>A AgroPulso ("nós", "plataforma") respeita sua privacidade e está comprometida em proteger seus dados pessoais, em conformidade com a Lei nº 13.709/2018 (LGPD).</p>

        <h2>1. Dados que coletamos</h2>
        <ul>
          <li><strong>Cadastro:</strong> nome, e-mail, senha (armazenada apenas como hash BCrypt) e telefone (opcional).</li>
          <li><strong>Login:</strong> registro de autenticação (data, e-mail, IP e navegador), inclusive tentativas falhas.</li>
          <li><strong>Dados de uso:</strong> propriedades, talhões, cultura, área, coordenadas geográficas e data de plantio que você cadastrar.</li>
          <li><strong>Dados climáticos:</strong> obtidos de fontes públicas (NASA POWER e OpenWeather) para as coordenadas dos seus talhões. Quando usa login com Google, recebemos nome, e-mail e status de verificação do e-mail.</li>
        </ul>

        <h2>2. Finalidade</h2>
        <p>Usamos os dados para: autenticar você, exibir indicadores agronômicos e previsões climáticas, gerar alertas, manter registro de acessos para segurança e cumprir obrigações legais.</p>

        <h2>3. Base legal</h2>
        <p>Consentimento (cadastro e uso da plataforma), execução de contrato (prestação do serviço) e legítimo interesse (segurança e prevenção a fraudes).</p>

        <h2>4. Compartilhamento</h2>
        <p><strong>Não vendemos nem compartilhamos seus dados com terceiros para fins publicitários.</strong> Usamos apenas provedores de infraestrutura (hospedagem Render, banco PostgreSQL) e fontes climáticas públicas. Suas credenciais de acesso à API externa são mantidas em variáveis de ambiente, fora do código.</p>

        <h2>5. Retenção e segurança</h2>
        <p>Senhas são armazenadas como hash BCrypt (não reversível). Tokens de atualização são salvos apenas como hash SHA-256. Os dados são mantidos enquanto sua conta estiver ativa. Você pode solicitar a exclusão a qualquer momento.</p>

        <h2>6. Seus direitos (LGPD)</h2>
        <p>Você pode solicitar: confirmação da existência de tratamento, acesso aos dados, correção, anonimização, bloqueio, exclusão e portabilidade. Para isso, entre em contato pelo e-mail abaixo.</p>

        <h2>7. Cookies e tecnologias similares</h2>
        <p>A plataforma não utiliza cookies de rastreamento publicitário. Tokens de autenticação são armazenados no armazenamento local do navegador para manter sua sessão.</p>

        <h2>8. Contato</h2>
        <p>Responsável pelo tratamento: Diogo Silva.<br>E-mail: <a href="mailto:diogo.dvs.white@gmail.com">diogo.dvs.white@gmail.com</a></p>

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
    p, li { color:var(--color-text); line-height:1.7; font-size:14px; }
    ul { padding-left:20px; } li { margin:6px 0; }
    a { color:var(--color-primary-light); }
    .footer { margin-top:30px; padding-top:18px; border-top:1px solid var(--color-border);
      text-align:center; color:var(--color-text-secondary); font-size:12px; }
  `]
})
export class PrivacyComponent {}
