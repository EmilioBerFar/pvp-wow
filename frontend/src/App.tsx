import BoardView from './board/BoardView';
import MyCharacters from './characters/MyCharacters';
import AcceptScreen from './joinRequests/AcceptScreen';
import SentRequests from './joinRequests/SentRequests';

export default function App() {
  return (
    <main>
      <h1>pvp-wow — LFG board</h1>
      <BoardView />
      <MyCharacters />
      <AcceptScreen />
      <SentRequests />
    </main>
  );
}
