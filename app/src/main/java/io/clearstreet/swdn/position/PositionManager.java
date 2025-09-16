package io.clearstreet.swdn.position;

import io.clearstreet.swdn.api.PositionApi;
import io.clearstreet.swdn.api.TradeApi;
import io.clearstreet.swdn.model.Position;
import io.clearstreet.swdn.model.Trade;
import io.clearstreet.swdn.model.TradeSide;
import io.clearstreet.swdn.model.TradeType;
import io.clearstreet.swdn.refdata.ReferenceDataRepository;

import java.util.*;

public class PositionManager implements TradeApi, PositionApi {

  private final ReferenceDataRepository referenceDataManager;
  private static final List<Trade> trades = new ArrayList<>();

  public PositionManager(ReferenceDataRepository referenceDataManager) {
    this.referenceDataManager = referenceDataManager;
  }

  @Override
  public boolean enterTrade(Trade trade) {
      if (trade.tradeType() == TradeType.NEW) {
          trades.add(trade);
          return true;
      } else if (trade.tradeType() == TradeType.CANCEL) {
          return trades.removeIf(t -> t.tradeId().equals(trade.tradeId()));
      } else if (trade.tradeType() == TradeType.REPLACE) {
          for (int i = 0; i < trades.size(); i++) {
              if (trades.get(i).tradeId().equals(trade.tradeId())) {
                  trades.set(i, trade);
                  return true;
              }
          }
          return false;
      }
      return false;
  }

  @Override
  public List<Position> getPositionsForMember(String memberName) {
      Map<PositionKey, Position> positions = new HashMap<>();
      List<String> accounts = referenceDataManager.getMemberAccounts(memberName);
      for (Trade trade : trades) {
          if (accounts.contains(trade.accountName())) {
              PositionKey key = new PositionKey(memberName, trade.instrumentName());
              Position position = positions.get(key);
              if (position == null) {
                  position = new Position(memberName, trade.instrumentName(), 0, 0);
              }
              int tradeSide = TradeSide.BUY.equals(trade.side()) ? 1 : -1;
              positions.put(key, new Position(memberName, trade.instrumentName(),
                      position.quantity() + trade.quantity() * tradeSide,
                      position.initialValue() + trade.quantity() * trade.price() * tradeSide));
          }
      }
      return new ArrayList<>(positions.values());
  }

  public List<Position> getPositionsForAccount(String accountName) {
        Map<PositionKey, Position> positions = new HashMap<>();
        for (Trade trade : trades) {
            if (trade.accountName().equals(accountName)) {
                PositionKey key = new PositionKey(trade.accountName(), trade.instrumentName());
                Position position = positions.getOrDefault(key, new Position(trade.accountName(), trade.instrumentName(), 0, 0));
                int tradeSide = TradeSide.BUY.equals(trade.side()) ? 1 : -1;
                positions.put(key, new Position(
                        trade.accountName(),
                        trade.instrumentName(),
                        position.quantity() + trade.quantity() * tradeSide,
                        position.initialValue() + trade.quantity() * trade.price() * tradeSide
                ));
            }
        }
        return new ArrayList<>(positions.values());
  }
  /*@Override
  public List<Position> getPositionsForAccount(String accountName) {
    Map<PositionKey, Position> positions = new HashMap<>();
    for (Trade trade : trades) {
      if (trade.accountName().equals(accountName)) {
        PositionKey key = new PositionKey(trade.accountName(), trade.instrumentName());
        Position position = positions.get(key);
        int tradeSide = 1;
        if (TradeSide.BUY != trade.side()) {
            tradeSide = -1;
        }

        if (position == null) {
          position = new Position(trade.accountName(), trade.instrumentName(), 0, 0);
        }
        positions.put(key, new Position(trade.accountName(), trade.instrumentName(),
            position.quantity() + trade.quantity() * tradeSide,
            position.initialValue() + trade.quantity() * trade.price() * tradeSide));
      }
    }
    return new ArrayList<>(positions.values());
  }*/

  private record PositionKey(String accountName, String instrumentName) {

  }
}
