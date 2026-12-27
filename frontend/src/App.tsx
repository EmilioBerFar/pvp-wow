import { useState } from 'react';
import BoardView from './board/BoardView';
import MyCharacters from './characters/MyCharacters';
import AcceptScreen from './joinRequests/AcceptScreen';
import SentRequests from './joinRequests/SentRequests';
import SessionBar from './session/SessionBar';

export default function App() {
  const [signedIn, setSignedIn] = useState(false);

  return (
    <main>
      <SessionBar onSignedInChange={setSignedIn} />
      <BoardView />
      {signedIn && (
        <>
          <MyCharacters />
          <AcceptScreen />
          <SentRequests />
        </>
      )}
    </main>
  );
}
