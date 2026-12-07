import BoardView from './board/BoardView';
import MyCharacters from './characters/MyCharacters';

export default function App() {
  return (
    <main>
      <h1>pvp-wow — LFG board</h1>
      <BoardView />
      <MyCharacters />
    </main>
  );
}
