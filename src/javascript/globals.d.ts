declare global {
  interface Window {
    contextJsParameters: {
      siteKey?: string;
      uilang?: string;
      lang?: string;
      currentUser?: string;
    };
  }
}

export {};
