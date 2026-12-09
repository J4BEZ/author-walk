import {Navigate, useLocation} from "react-router-dom";
import {useAuth} from "../features/auth/hooks/useAuth.js";
import {useMyBooks} from "../features/books/hooks/useBooks.js";
import Books from "./Books.jsx";

function MyBooks() {
  const {user, token, checking, clearAuth} = useAuth();
  const {key} = useLocation();
  const booksState = useMyBooks(!checking && user ? token : null, clearAuth, key);

  if (!checking && !user) {
    return <Navigate to="/login" replace state={{accountNotice: "내 작품을 보려면 로그인해 주세요."}} />;
  }

  return (
    <Books
      booksState={booksState}
      title="내 작품"
      emptyMessage="등록한 작품이 없습니다."
      allowAuthorIdSearch={false}
    />
  );
}

export default MyBooks;
