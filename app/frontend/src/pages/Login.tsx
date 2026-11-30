import React, { useState, type FormEvent } from 'react';
import { Navigate, useNavigate } from 'react-router-dom';
import { AlertTriangle, Eye, EyeOff, LogIn, RotateCw } from 'lucide-react';
import { useAuth } from '../contexts/AuthContext';
import { toProblem } from '../services/apiClient';
import { obterRotaInicialPorRole } from '../utils/rotasPorCargo';

export const Login: React.FC = () => {
  const navigate = useNavigate();
  const { autenticado, verificandoSessao, sessao, login, avisoSessao, limparAviso } = useAuth();
  const destino = obterRotaInicialPorRole(sessao?.role);

  const [username, setUsername] = useState('');
  const [senha, setSenha] = useState('');
  const [mostrarSenha, setMostrarSenha] = useState(false);
  const [carregando, setCarregando] = useState(false);
  const [erro, setErro] = useState('');

  if (verificandoSessao) {
    return (
      <div className="w-full flex flex-col items-center justify-center py-12">
        <div className="inline-block animate-spin rounded-full h-8 w-8 border-b-2 border-ifpb-teal" />
      </div>
    );
  }

  if (autenticado) return <Navigate to={destino} replace />;

  async function entrar(evento: FormEvent<HTMLFormElement>) {
    evento.preventDefault();
    if (!username.trim() || !senha) {
      setErro('Informe o username e a senha.');
      return;
    }
    setErro('');
    limparAviso();
    setCarregando(true);
    try {
      const novaSessao = await login(username, senha);
      navigate(obterRotaInicialPorRole(novaSessao.role), { replace: true });
    } catch (falha: unknown) {
      const prob = toProblem(falha, 'Não foi possível entrar', 'Não foi possível entrar. Tente novamente.');
      if (prob.status === 429 && prob.retryAfterSeconds && !/\d+\s*segundo/i.test(prob.detail)) {
        setErro(`${prob.detail} Aguarde ${prob.retryAfterSeconds}s antes de tentar novamente.`);
      } else {
        setErro(prob.detail);
      }
    } finally {
      setCarregando(false);
    }
  }

  return (
    <div className="w-full flex flex-col justify-center">
      <section className="max-w-md w-full mx-auto bg-white border border-gray-200 rounded-xl shadow-sm p-6 sm:p-8 space-y-5">
        <div>
          <h1 className="text-xl font-bold text-ifpb-teal">Entrar no SIGI-CLAI</h1>
          <p className="text-sm text-gray-600 mt-1">Use uma conta cadastrada no sistema.</p>
        </div>

        {avisoSessao && (
          <div
            role="alert"
            className="flex items-start gap-2 text-sm text-amber-900 bg-amber-50 border border-amber-200 p-3 rounded-lg"
          >
            <AlertTriangle className="w-4 h-4 mt-0.5 shrink-0 text-amber-600" />
            <div>
              <p className="font-semibold">Sessão encerrada</p>
              <p>{avisoSessao}</p>
            </div>
          </div>
        )}

        <form onSubmit={entrar} className="space-y-4">
          <label className="block text-sm font-medium text-gray-700">
            Username
            <input
              type="text"
              autoComplete="username"
              required
              value={username}
              onChange={(e) => setUsername(e.target.value)}
              className="mt-1 block w-full rounded-lg border border-gray-300 p-2.5 text-sm focus:outline-none focus:ring-2 focus:ring-ifpb-teal/30 focus:border-ifpb-teal"
              placeholder="nome.cargo"
            />
          </label>
          <div>
            <label htmlFor="login-senha" className="block text-sm font-medium text-gray-700 mb-1">
              Senha
            </label>
            <div className="relative">
              <input
                id="login-senha"
                type={mostrarSenha ? 'text' : 'password'}
                autoComplete="current-password"
                required
                value={senha}
                onChange={(e) => setSenha(e.target.value)}
                className="block w-full rounded-lg border border-gray-300 p-2.5 pr-10 text-sm focus:outline-none focus:ring-2 focus:ring-ifpb-teal/30 focus:border-ifpb-teal"
              />
              <button
                type="button"
                onClick={() => setMostrarSenha((v) => !v)}
                className="absolute right-3 top-1/2 -translate-y-1/2 text-gray-400 hover:text-gray-600 cursor-pointer"
                title={mostrarSenha ? 'Ocultar senha' : 'Ver senha'}
                aria-label={mostrarSenha ? 'Ocultar senha' : 'Ver senha'}
                aria-pressed={mostrarSenha}
              >
                {mostrarSenha ? <EyeOff className="w-4 h-4" /> : <Eye className="w-4 h-4" />}
              </button>
            </div>
          </div>
          {erro && (
            <p role="alert" className="text-sm text-red-700 bg-red-50 p-3 rounded-lg border border-red-200">
              {erro}
            </p>
          )}
          <button
            type="submit"
            disabled={carregando}
            className="w-full inline-flex items-center justify-center gap-2 rounded-lg bg-ifpb-teal hover:bg-ifpb-tealHover text-white font-semibold p-2.5 disabled:opacity-50 cursor-pointer transition-colors shadow-xs"
          >
            {carregando ? (
              <>
                <RotateCw className="w-4 h-4 animate-spin" />
                <span>Entrando...</span>
              </>
            ) : (
              <>
                <LogIn className="w-4 h-4" />
                <span>Entrar</span>
              </>
            )}
          </button>
        </form>
      </section>
    </div>
  );
};

export default Login;
