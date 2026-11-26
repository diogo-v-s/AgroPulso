-- Campo de telefone opcional no cadastro
ALTER TABLE users ADD COLUMN IF NOT EXISTS phone VARCHAR(30);
