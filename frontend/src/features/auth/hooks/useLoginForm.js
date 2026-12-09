// 로그인 폼 : 입력 State, 제출, 실패 메시지 (화면 마크업은 pages/Login.jsx)
import { useState } from 'react';
import { useAuth } from './useAuth.js';

/**
 * @param {{ onSuccess?: () => void }} [options]  로그인에 성공하면 부를 함수 (예 : 메인으로 이동)
 */
export function useLoginForm({ onSuccess } = {}) {
  const { login } = useAuth();

  const [form, setForm] = useState({ userId: '', password: '' });
  const [error, setError] = useState('');
  const [submitting, setSubmitting] = useState(false);

  /** @param {import('react').ChangeEvent<HTMLInputElement>} e */
  const handleChange = (e) => {
    const { name, value } = e.target;
    setForm((prev) => ({ ...prev, [name]: value }));
    setError('');
  };

  /** @param {import('react').SubmitEvent<HTMLFormElement>} e */
  const handleSubmit = async (e) => {
    e.preventDefault();
    if (submitting) return; // 두 번 눌러도 요청은 한 번

    const userId = form.userId.trim();
    if (!userId) {
      setError('아이디를 입력해 주세요.');
      return;
    }
    if (!form.password) {
      setError('비밀번호를 입력해 주세요.');
      return;
    }

    setSubmitting(true);
    try {
      await login(userId, form.password);
      onSuccess?.();
    } catch (err) {
      // 401 : 서버가 보낸 '아이디 또는 비밀번호가 맞지 않습니다.' (어느 칸이 틀렸는지는 일부러 알려 주지 않음)
      if (err instanceof TypeError) {
        setError('로그인 서버에 연결하지 못했어요. 접속 주소와 서버 상태를 확인해 주세요.');
      } else if (err instanceof Error && err.name === 'TimeoutError') {
        setError('로그인 서버 응답이 지연됐어요. 잠시 후 다시 시도해 주세요.');
      } else {
        setError(err instanceof Error ? err.message : '로그인에 실패했습니다.');
      }
    } finally {
      setSubmitting(false);
    }
  };

  return { form, error, submitting, handleChange, handleSubmit };
}
