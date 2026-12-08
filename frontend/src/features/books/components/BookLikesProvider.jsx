import {BookLikesContext, useBookLikesState} from "../hooks/useBooks.js";

/** @param {{ children: import('react').ReactNode, token: string | null, onSessionExpired: (token: string) => boolean }} props */
function BookLikesProvider({children, token, onSessionExpired}) {
  const likes = useBookLikesState(token, onSessionExpired);
  return (
    <BookLikesContext.Provider value={likes}>
      {children}
    </BookLikesContext.Provider>
  );
}

export default BookLikesProvider;
