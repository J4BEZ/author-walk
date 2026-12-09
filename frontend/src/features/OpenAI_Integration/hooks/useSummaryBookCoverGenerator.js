import { useEffect, useRef, useState } from 'react';
import { generateBookCover } from '../../books/api/booksApi.js';
import { summarizeBook } from '../api/openaiBookAnalysisApi.js';

/**
 * @param {{ title: string, author: string, content?: string, genre?: string, summary?: string, token: string | null,
 * onSessionExpired: (token: string) => boolean,
 * onSave?: (dataUrl: string) => Promise<void> }} options
 */
export function useSummaryBookCoverGenerator({ title, author, content, genre, summary, token, onSessionExpired, onSave }) {
  const [cover, setCover] = useState('');
  const [generating, setGenerating] = useState(false);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState(/** @type {string | null} */ (null));
  const [message, setMessage] = useState(/** @type {string | null} */ (null));
  const busyRef = useRef(false);
  const mountedRef = useRef(false);

  useEffect(() => {
    mountedRef.current = true;
    return () => {
      mountedRef.current = false;
    };
  }, []);

  const getGenerateError = (error) => {
    const status = error?.cause?.status;
    if (status === 400) return error.message;
    if (status === 401) return '로그인이 만료됐어요. 다시 로그인해 주세요.';
    if (status === 403) return '표지를 생성할 권한이 없어요.';
    if (status === 429) return '표지 생성 요청 한도에 도달했어요.';
    if (status === 502) return '이미지 생성 서비스에 연결하지 못했어요. 다시 시도해 주세요.';
    if (status === 504 || error?.name === 'TimeoutError') return '표지 생성 응답이 지연됐어요. 잠시 후 다시 시도해 주세요.';
    if (error instanceof TypeError) return '서버에 연결하지 못했어요.';
    return '표지를 생성하지 못했어요. 다시 시도해 주세요.';
  };

  const generate = async () => {
    if (!token || busyRef.current) return;
    busyRef.current = true;
    setGenerating(true);
    setError(null);
    setMessage(null);
    try {
      // 본문 기반 표지는 BOOK-07에서 장르와 요약을 받은 뒤 BOOK-08로 생성합니다.
      const coverInput = content === undefined
        ? { genre, summary }
        : await summarizeBook({ title, content }, token);
      if (!mountedRef.current) return;

      const image = await generateBookCover(
        { title, author, genre: coverInput.genre, summary: coverInput.summary },
        token,
      );
      if (mountedRef.current) setCover(image);
    } catch (error) {
      if (error?.cause?.status === 401) onSessionExpired(token);
      if (mountedRef.current) setError(getGenerateError(error));
    } finally {
      busyRef.current = false;
      if (mountedRef.current) setGenerating(false);
    }
  };

  const save = async () => {
    if (!cover || !onSave || busyRef.current) return;
    busyRef.current = true;
    setSaving(true);
    setError(null);
    setMessage(null);
    try {
      await onSave(cover);
      if (mountedRef.current) setMessage('표지를 저장했습니다.');
    } catch (e) {
      if (mountedRef.current) setError(e instanceof Error ? e.message : '표지 저장에 실패했습니다.');
    } finally {
      busyRef.current = false;
      if (mountedRef.current) setSaving(false);
    }
  };

  return { cover, generating, saving, error, message, generate, save };
}
