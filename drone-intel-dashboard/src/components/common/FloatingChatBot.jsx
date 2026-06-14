import React, { useState, useRef, useEffect } from 'react';
import Icons from './Icons';
import './FloatingChatBot.css';

const FloatingChatBot = () => {
  const [isOpen, setIsOpen] = useState(false);
  const [messages, setMessages] = useState([
    {
      from: 'ai',
      text: 'Hi! I\'m your AI assistant. How can I help you today?',
      timestamp: new Date()
    }
  ]);
  const [input, setInput] = useState('');
  const [isTyping, setIsTyping] = useState(false);
  const messagesEndRef = useRef(null);

  const scrollToBottom = () => {
    messagesEndRef.current?.scrollIntoView({ behavior: 'smooth' });
  };

  useEffect(() => {
    scrollToBottom();
  }, [messages]);

  const handleSend = async () => {
    const text = input.trim();
    if (!text) return;

    const userMessage = {
      from: 'user',
      text,
      timestamp: new Date()
    };

    setMessages(prev => [...prev, userMessage]);
    setInput('');
    setIsTyping(true);

    try {
      const { sendChatMessage } = await import('../../services/chatService');
      const conversationHistory = messages.slice(-5).map(msg => ({
        role: msg.from === 'user' ? 'user' : 'assistant',
        content: msg.text
      }));
      
      const response = await sendChatMessage(text, conversationHistory);
      
      const aiResponse = {
        from: 'ai',
        text: response.answer || "I received a response, but it was empty.",
        timestamp: new Date()
      };
      
      setMessages(prev => [...prev, aiResponse]);
    } catch (error) {
      console.error("Floating chat error:", error);
      const aiResponse = {
        from: 'ai',
        text: `⚠️ Error connecting to RAG service. Please try the full Chat page.`,
        timestamp: new Date()
      };
      setMessages(prev => [...prev, aiResponse]);
    } finally {
      setIsTyping(false);
    }
  };

  const handleKeyPress = (e) => {
    if (e.key === 'Enter' && !e.shiftKey) {
      e.preventDefault();
      handleSend();
    }
  };

  const toggleChat = () => {
    setIsOpen(!isOpen);
  };

  return (
    <>
      
      <button 
        className={`floating-chat-button ${isOpen ? 'open' : ''}`}
        onClick={toggleChat}
        aria-label="Open chat"
      >
        <Icons.ChatBotCircle size={22} />
      </button>

      
      {isOpen && (
        <div className="floating-chat-popup glass-card">
          
          <div className="floating-chat-header">
            <div className="chat-header-info">
              <Icons.Bot size={20} />
              <div>
                <div className="chat-header-title">AI Assistant</div>
                <div className="chat-header-status">Online</div>
              </div>
            </div>
            <button 
              className="close-chat-btn"
              onClick={toggleChat}
              aria-label="Close chat"
            >
              <Icons.X size={18} />
            </button>
          </div>

          
          <div className="floating-chat-messages">
            {messages.map((msg, index) => (
              <div key={index} className={`mini-message ${msg.from}`}>
                <div className="mini-message-content">
                  <div className="mini-message-text">{msg.text}</div>
                  <div className="mini-message-time">
                    {msg.timestamp.toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' })}
                  </div>
                </div>
              </div>
            ))}
            {isTyping && (
              <div className="mini-message ai">
                <div className="mini-message-content">
                  <div className="mini-typing-indicator">
                    <span></span>
                    <span></span>
                    <span></span>
                  </div>
                </div>
              </div>
            )}
            <div ref={messagesEndRef} />
          </div>

          
          <div className="floating-chat-input">
            <input
              type="text"
              className="mini-chat-input"
              placeholder="Type your message..."
              value={input}
              onChange={(e) => setInput(e.target.value)}
              onKeyPress={handleKeyPress}
            />
            <button 
              className="mini-send-btn"
              onClick={handleSend}
              disabled={!input.trim()}
            >
              <Icons.Send size={18} />
            </button>
          </div>
        </div>
      )}
    </>
  );
};

export default FloatingChatBot;
