import {Routes, Route, Navigate, matchPath, useLocation} from "react-router-dom";

import {useBookList} from "./features/books/hooks/useBooks.js";
import {useAuth} from "./features/auth/hooks/useAuth.js";
import BookLikesProvider from "./features/books/components/BookLikesProvider.jsx";

import Main from "./pages/Main.jsx";
import Signup from "./pages/SignUp.jsx";
import Login from "./pages/Login.jsx";
import Books from "./pages/Books.jsx";
import BookDetail from "./pages/BookDetail.jsx";
import BookCreate from "./pages/BookCreate.jsx";
import BookEdit from "./pages/BookEdit.jsx";
import MyPage from "./pages/MyPage.jsx";
import MyBooks from "./pages/MyBooks.jsx";
import NotFound from "./pages/NotFound.jsx";

function App() {
  const {token, clearAuth} = useAuth();
  return (
    <BookLikesProvider token={token} onSessionExpired={clearAuth}>
      <AppRoutes token={token} />
    </BookLikesProvider>
  );
}

function AppRoutes({token}) {
  const {pathname, key} = useLocation();
  const isListPage = matchPath("/main", pathname) || matchPath("/books", pathname);
  const booksState = useBookList(token, isListPage ? key : null);

  return (
    <Routes>
      <Route path="/" element={<Navigate to="/main" replace />} />
      <Route path="/main" element={<Main booksState={booksState} />} />
      <Route path="/signup" element={<Signup />} />
      <Route path="/login" element={<Login />} />
      <Route path="/mypage" element={<MyPage />} />
      <Route path="/my-books" element={<MyBooks />} />
      <Route path="/books" element={<Books booksState={booksState} />} />
      <Route
        path="/books/new"
        element={<BookCreate addBook={booksState.addBook} />}
      />
      <Route
        path="/books/:id/edit"
        element={<BookEdit editBook={booksState.editBook} changeCover={booksState.changeCover} />}
      />
      <Route
        path="/books/:id"
        element={<BookDetail removeBook={booksState.removeBook} />}
      />
      {/* 위 어느 주소에도 맞지 않으면 (아직 없는 메뉴 등) 준비 중 화면 */}
      <Route path="*" element={<NotFound />} />
    </Routes>
  );
}

export default App;
