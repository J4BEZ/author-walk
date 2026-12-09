// 도서 State 와 booksApi 를 잇는 커스텀 훅 예시
//
// 훅 : useState, useEffect 처럼 이름이 use 로 시작하는 함수입니다.
//      커스텀 훅은 그 훅들을 묶어 "State + 불러오기 + 바꾸기" 를 한 함수로 만든 것입니다.
//
// 나눈 이유
// - 화면 컴포넌트는 받은 값으로 그리기만 하면 됩니다 (fetch, 로딩, 에러 처리를 몰라도 됨)
// - 같은 로직을 목록, 메인, 상세 화면이 함께 씁니다 (복사해 붙이지 않음)
// - 서버가 바뀌어도 (5차 Spring Boot) 화면 코드는 그대로입니다
//
// 규칙 : 컴포넌트 맨 위에서만 부르고 (if, 반복문 안 X), useBookList() 는 공통 부모 (App) 에서 한 번만 부릅니다
//        검색, 정렬은 각 페이지가 queryBooks 로 계산합니다 (훅은 전체 목록만 들고 있음)

import { createContext, useContext, useState, useEffect, useRef, useCallback } from 'react';
import {
  getBooks, getMyBooks, getBook, createBook, updateBook, saveCover, deleteBook, toggleBookLike,
} from '../api/booksApi.js';

/** @import { BookView, NewBookInput, BookChanges } from '../types.js' */

export const BookLikesContext = createContext(
  /** @type {ReturnType<typeof useBookLikesState> | null} */ (null),
);

export function useBookLikes() {
  const likes = useContext(BookLikesContext);
  if (!likes) throw new Error('BookLikesProvider가 필요합니다');
  return likes;
}

/**
 * @param {string | null} token
 * @param {(token: string) => boolean} onSessionExpired
 */
export function useBookLikesState(token, onSessionExpired) {
  const [session, setSession] = useState(() => ({
    token,
    results: new Map(/** @type {[number, { liked: boolean, likes: number, order: number }][]} */ ([])),
  }));
  if (session.token !== token) setSession({ token, results: new Map() });

  const [likingIds, setLikingIds] = useState(() => new Set(/** @type {number[]} */ ([])));
  const pendingLikes = useRef(new Set(/** @type {number[]} */ ([])));
  const requestOrder = useRef(0);
  const startLikeRead = useCallback(() => ++requestOrder.current, []);

  /** @param {BookView[]} books @param {string | null} requestToken @param {number} order */
  const applyBookLikes = useCallback((books, requestToken, order) => {
    setSession((current) => {
      if (current.token !== requestToken) return current;
      const results = new Map(current.results);
      for (const {id, liked, likes} of books) {
        if (typeof liked !== 'boolean' || typeof likes !== 'number') continue;
        if ((results.get(id)?.order ?? 0) < order) results.set(id, { liked, likes, order });
      }
      return { ...current, results };
    });
  }, []);

  /** @param {number} id */
  const likeBook = async (id) => {
    // 페이지를 이동하거나 다시 렌더링되기 전에도 같은 도서의 요청은 하나만 보냅니다.
    const pending = pendingLikes.current;
    if (!token || pending.has(id)) return;
    pending.add(id);
    setLikingIds(new Set(pending));
    try {
      const result = await toggleBookLike(id, token);
      // 토글 완료 전에 시작한 조회가 늦게 와도 최신 토글 결과를 유지합니다.
      const order = ++requestOrder.current;
      setSession((current) => current.token === token
        ? { ...current, results: new Map(current.results).set(id, { ...result, order }) }
        : current);
    } catch (error) {
      if (error?.cause?.status === 401) onSessionExpired(token);
      throw error;
    } finally {
      pending.delete(id);
      setLikingIds(new Set(pending));
    }
  };

  /** @param {BookView} book */
  const getBookLike = (book) => session.results.get(book.id) ?? { liked: undefined, likes: book.likes ?? 0 };

  /** @param {number} id */
  const clearBookLikes = (id) => {
    setSession((current) => {
      if (!current.results.has(id)) return current;
      const results = new Map(current.results);
      results.delete(id);
      return { ...current, results };
    });
  };

  return { likeBook, getBookLike, likingIds, clearBookLikes, startLikeRead, applyBookLikes, canLike: Boolean(token) };
}

/**
 * 에러를 화면에 보여 줄 문구로 바꿉니다
 * @param {unknown} e
 * @param {string} fallback  그 밖의 실패일 때 문구
 * @returns {string}
 */
function toMessage(e, fallback) {
  if (e instanceof Error && e.name === 'TimeoutError') return '서버 응답이 느려요';
  if (e instanceof Error && e.cause === 404) return '도서를 찾을 수 없어요';
  return fallback;
}


/**
 * 전체 도서 목록 훅 : 전체 목록, 로딩, 에러와 등록, 수정, 표지 저장, 삭제, 새로고침 함수를 반환합니다
 *
 * App 에서 한 번만 부르고 페이지에는 props 로 내려 줍니다.
 * 등록, 수정, 삭제 함수는 성공하면 목록 State 까지 고치고, 실패하면 에러를 던집니다.
 * (화면에서는 try / catch 로 감싸 실패 문구를 보여 줍니다.)
 *
 * @param {string | null} [token]  로그인 토큰 (App 이 useAuth 에서 꺼내 넘김, books 가 auth 를 직접 import 하지 않도록)
 * @param {string | null} [listVisitKey] 목록 화면 방문 키. null이면 자동으로 조회하지 않습니다.
 * @returns 훅에서 제공하는 값들 (전체 목록, 로딩, 에러 상태와 CRUD 함수)
 */
export function useBookList(token = null, listVisitKey) {
  const [books, setBooks] = useState(/** @type {BookView[]} */ ([]));
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(/** @type {string | null} */ (null));
  const [loadedToken, setLoadedToken] = useState(token);
  const likes = useContext(BookLikesContext);
  const { startLikeRead, applyBookLikes } = likes ?? {};
  const latestRequest = useRef(0);

  const loadBooks = useCallback(() => {
    const requestId = ++latestRequest.current;
    const order = startLikeRead?.();
    const isLatest = () => requestId === latestRequest.current;

    return getBooks(undefined, token)
      .then((data) => {
        if (!isLatest()) return;
        setBooks(data);
        setError(null);
        if (order !== undefined) applyBookLikes?.(data, token, order);
      })
      .catch((error) => {
        if (!isLatest()) return;
        console.error(error);
        setError(toMessage(error, '도서 목록을 불러오지 못했어요'));
      })
      .finally(() => {
        if (!isLatest()) return;
        setLoadedToken(token);
        setLoading(false);
      });
  }, [token, startLikeRead, applyBookLikes]);

  useEffect(() => {
    if (listVisitKey === null) return;
    void loadBooks();
    return () => { latestRequest.current += 1; };
  }, [loadBooks, listVisitKey]);

  const reload = () => {
    setLoading(true);
    setError(null);
    return loadBooks();
  };

  /**
   * 등록 : 서버가 돌려준 저장본을 목록 맨 앞에 붙입니다   
   * (주인은 서버가 토큰으로 정함)
   * @param {NewBookInput} input
   * @returns {Promise<BookView>}
   */
  const addBook = async (input) => {
    const saved = await createBook(input, token);

    // 훅의 목록은 항상 전체라, 새 책을 맨 앞에 붙인 새 배열로 교체 (불변성 : 펼쳐서 복사)
    setBooks((prev) => [saved, ...prev]);
    return saved;
  };

  // 아래 수정, 표지, 삭제는 페이지가 세 번째 인자로 아이디, 비밀번호 (credentials) 를 아직 넘기지만 받지 않습니다
  // (누구인지는 token 으로만) -> 페이지에서 그 인자를 지워도 동작이 같음

  /**
   * 수정 : PATCH (서버가 토큰으로 주인 확인) -> 목록에서 그 도서만 바꿔 끼우기
   * @param {number} id
   * @param {BookChanges} changes
   * @returns {Promise<BookView>}
   */
  const editBook = async (id, changes) => {
    const updated = await updateBook(id, changes, token);
    setBooks((prev) => prev.map((b) => (b.id === id ? updated : b)));
    return updated;
  };

  /**
   * 표지를 저장하거나 제거한 뒤 목록에 서버 응답을 반영합니다.
   * @param {number} id
   * @param {string | null} coverImageUrl
   * @returns {Promise<BookView>}
   */
  const changeCover = async (id, coverImageUrl) => {
    const updated = await saveCover(id, coverImageUrl, token);
    setBooks((prev) => prev.map((b) => (b.id === id ? updated : b)));
    return updated;
  };

  /**
   * 삭제 : DELETE (서버가 토큰으로 주인 확인) -> 목록에서 빼기
   * @param {number} id
   * @returns {Promise<void>}
   */
  const removeBook = async (id) => {
    await deleteBook(id, token);
    setBooks((prev) => prev.filter((b) => b.id !== id));
    likes?.clearBookLikes(id);
  };

  return {
    books,
    loading: loading || loadedToken !== token,
    error: loadedToken === token ? error : null,
    reload, addBook, editBook, changeCover, removeBook,
  };
}

/** @typedef {ReturnType<typeof useBookList>} BookListState  useBookList 가 반환하는 값 (페이지 props 타입에 사용) */

/**
 * @param {string | null} token
 * @param {(token: string) => boolean} onSessionExpired
 * @param {string} [listVisitKey]
 */
export function useMyBooks(token, onSessionExpired, listVisitKey) {
  const [result, setResult] = useState(/** @type {{ token: string, books: BookView[], error: string | null } | null} */ (null));
  const { startLikeRead, applyBookLikes } = useContext(BookLikesContext) ?? {};

  useEffect(() => {
    if (!token) return;
    let ignore = false;
    const order = startLikeRead?.();

    getMyBooks(token)
      .then((books) => {
        if (ignore) return;
        setResult({ token, books, error: null });
        if (order !== undefined) applyBookLikes?.(books, token, order);
      })
      .catch((error) => {
        if (ignore) return;
        if (error?.cause?.status === 401 && onSessionExpired(token)) return;
        setResult({ token, books: [], error: toMessage(error, '내 작품 목록을 불러오지 못했어요') });
      });

    return () => { ignore = true; };
  }, [token, onSessionExpired, startLikeRead, applyBookLikes, listVisitKey]);

  const current = result?.token === token ? result : null;
  return { books: current?.books ?? [], loading: current === null, error: current?.error ?? null };
}

/**
 * 도서 한 권 화면용 훅 (상세, 수정 화면) : id 가 바뀌면 다시 불러옵니다
 * @param {number | string | null} id  아직 고른 도서가 없으면 null
 * @param {string | null} [token]
 */
export function useBookDetail(id, token = null) {
  const [book, setBook] = useState(/** @type {BookView | null} */ (null));
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState(/** @type {string | null} */ (null));
  const { startLikeRead, applyBookLikes } = useContext(BookLikesContext) ?? {};

  useEffect(() => {
    if (id === null) return;
    let ignore = false; // id 가 빨리 바뀌면 늦게 온 이전 응답은 버리기
    const order = startLikeRead?.();

    const load = async () => {
      setLoading(true);
      setError(null);
      try {
        const found = await getBook(id, token);
        if (!ignore) {
          setBook(found);
          if (order !== undefined) applyBookLikes?.([found], token, order);
        }
      } catch (e) {
        console.error(e);
        const message = e instanceof Error && e.cause?.status === 400
          ? '잘못된 작품 번호예요.'
          : toMessage(e, '도서를 불러오지 못했어요');
        if (!ignore) setError(message);
      } finally {
        if (!ignore) setLoading(false);
      }
    };
    load();

    return () => {
      ignore = true;
    };
  }, [id, token, startLikeRead, applyBookLikes]);

  // setBook 도 돌려줘서, 수정이나 표지 저장 후 받은 값으로 바로 바꿀 수 있게
  return { book, loading, error, setBook };
}


// 옛 경로 (다음 정리 때 삭제 예정)
/** @deprecated useBookList 를 써 주세요 */
export const useBooks = useBookList;

/** @deprecated useBookDetail 을 써 주세요 */
export const useBook = useBookDetail;
