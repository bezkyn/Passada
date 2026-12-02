Correções da auditoria técnica: dados de treino mais precisos, backup completo e mais privacidade.

### Precisão
- GPS ignora pontos imprecisos (mais de 25 m) e saltos impossíveis para o tipo de atividade
- A distância percorrida durante uma pausa manual não entra mais no total nem nas parciais
- Calorias salvas passam a considerar a subida; subida ao vivo sem somar o ruído da altitude
- Ritmo atual vai a zero quando você para
- Tempo ativo não muda se a hora do celular for ajustada durante o treino
- Cortar o início ou o fim de uma atividade mantém as pausas gravadas

### Gravação
- Atividades com mais de 4 horas mantêm o celular acordado até o fim
- Se o Android reiniciar a gravação em segundo plano, abrir o app devolve o GPS
- Ao finalizar, o salvamento roda fora da tela (sem travar em treinos longos) e não perde a distância se algo falhar
- Dica para tirar o Stride da otimização de bateria

### Backup e privacidade
- O backup agora inclui perfil, preferências, metas, lembretes, tênis, rotas favoritas e foto
- O histórico de GPS não vai mais para o backup automático do Google
- Atividades apagadas ou editadas são apagadas ou atualizadas no Health Connect
- Login do OpenStreetMap com proteção contra retorno forjado (state e PKCE)
- Importação de GPX protegida contra XML malicioso; localização fora dos logs

### Instalação
Baixe o `stride-1.0.1.apk` abaixo. Ele atualiza a 1.0.0 sem perder dados. Confira o arquivo pelo `.sha256` se quiser.
